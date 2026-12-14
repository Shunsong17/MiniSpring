import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;
import edu.course.minispring.annotation.Qualifier;
import edu.course.minispring.beans.ContainerState;

/**
 * 答辩现场演示程序：不依赖 IDE，也不需要 JUnit。
 *
 * <p>运行方式（在 minispring-project 目录先构建一次）：</p>
 * <pre>
 *   mvn -q -DskipTests package
 *   java -cp minispring-core/target/classes ..\docs\DefenseDemo.java
 * </pre>
 *
 * <p>依次演示：显式注册与按需创建、singleton 身份、prototype 身份、@Qualifier 选择、
 * 缺失 / 歧义 / 循环依赖三类错误信息、生命周期逆序销毁、关闭后拒绝获取。</p>
 */
public class DefenseDemo {

    // ---------- 演示用被测类（刻意不用测试模块里的替身，保证可独立运行） ----------

    public interface Notifier {
        String channel();
    }

    public static class EmailNotifier implements Notifier {
        @Override
        public String channel() {
            return "email";
        }
    }

    public static class SmsNotifier implements Notifier {
        @Override
        public String channel() {
            return "sms";
        }
    }

    public static class EmailClient {
        private final Notifier notifier;

        public EmailClient(Notifier notifier) {
            this.notifier = notifier;
        }

        public String channel() {
            return notifier.channel();
        }
    }

    public static class SmsClient {
        private final Notifier notifier;

        public SmsClient(@Qualifier("smsNotifier") Notifier notifier) {
            this.notifier = notifier;
        }

        public String channel() {
            return notifier.channel();
        }
    }

    public interface Storage {
        String name();
    }

    /** 需要 Storage，但演示时不注册它——用于展示“缺失依赖报缺失，而不是注入 null”。 */
    public static class ReportService {
        private final Storage storage;

        public ReportService(Storage storage) {
            this.storage = storage;
        }
    }

    public static class CycleA {
        public CycleA(CycleB b) {
        }
    }

    public static class CycleB {
        public CycleB(CycleA a) {
        }
    }

    public static class Tracked {
        static int constructions;
        static int inits;
        static int destroys;

        public Tracked() {
            constructions++;
        }

        @Init
        public void init() {
            inits++;
        }

        @Destroy
        public void destroy() {
            destroys++;
        }
    }

    public static class TrackedPrototype {
        static int constructions;

        public TrackedPrototype() {
            constructions++;
        }
    }

    // ---------- 演示 ----------

    public static void main(String[] args) {
        System.out.println("MiniSpring 容器内核演示（成员 A）");
        System.out.println("================================================");

        demoRegistrationAndScopes();
        demoQualifier();
        demoErrors();
        demoLifecycleAndClose();

        System.out.println();
        System.out.println("演示结束：以上输出全部来自真实运行。");
    }

    private static void demoRegistrationAndScopes() {
        System.out.println();
        System.out.println("[1] 显式注册 + 按需创建 + singleton 身份");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("repo", Tracked.class, ScopeType.SINGLETON);
            ctx.register("proto", TrackedPrototype.class, ScopeType.PROTOTYPE);
            System.out.println("    register 之后构造次数 = " + Tracked.constructions + "（register 只存定义）");

            ctx.start();
            System.out.println("    start 之后构造次数 = " + Tracked.constructions + "（启动不预创建单例）");

            Object first = ctx.getBean("repo");
            Object second = ctx.getBean("repo");
            System.out.println("    首次 getBean 后构造次数 = " + Tracked.constructions + "（按需创建）");
            System.out.println("    两次 getBean 同一引用 = " + (first == second));
            System.out.println("    构造 / 初始化次数 = " + Tracked.constructions + " / " + Tracked.inits);

            Object p1 = ctx.getBean("proto");
            Object p2 = ctx.getBean("proto");
            System.out.println("    prototype 两次不同实例 = " + (p1 != p2)
                    + "，构造次数 = " + TrackedPrototype.constructions);
        }
        System.out.println("    close 后销毁次数 = " + Tracked.destroys + "（prototype 不销毁）");
    }

    private static void demoQualifier() {
        System.out.println();
        System.out.println("[2] 两个同类型实现：@Qualifier 精确选择");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("emailNotifier", EmailNotifier.class, ScopeType.SINGLETON);
            ctx.register("smsNotifier", SmsNotifier.class, ScopeType.SINGLETON);
            ctx.register("smsClient", SmsClient.class, ScopeType.SINGLETON);
            ctx.start();
            System.out.println("    smsClient 注入到 = " + ctx.getBean(SmsClient.class).channel());
        }
    }

    private static void demoErrors() {
        System.out.println();
        System.out.println("[3] 三类错误信息（不是 null，也不是静默新建）");

        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("reportService", ReportService.class, ScopeType.SINGLETON);
            ctx.start();
            try {
                ctx.getBean("reportService");
            } catch (RuntimeException e) {
                System.out.println("    缺失 → " + e.getClass().getSimpleName());
                System.out.println("           " + firstLine(e.getMessage()));
            }
        }

        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("emailNotifier", EmailNotifier.class, ScopeType.SINGLETON);
            ctx.register("smsNotifier", SmsNotifier.class, ScopeType.SINGLETON);
            ctx.register("emailClient", EmailClient.class, ScopeType.SINGLETON);
            ctx.start();
            try {
                ctx.getBean("emailClient");
            } catch (RuntimeException e) {
                System.out.println("    歧义 → " + e.getClass().getSimpleName());
                System.out.println("           " + firstLine(e.getMessage()));
            }
        }

        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("cycleA", CycleA.class, ScopeType.SINGLETON);
            ctx.register("cycleB", CycleB.class, ScopeType.SINGLETON);
            ctx.start();
            try {
                ctx.getBean("cycleA");
            } catch (RuntimeException e) {
                System.out.println("    循环 → " + e.getClass().getSimpleName());
                System.out.println("           " + firstLine(e.getMessage()));
            }
        }
    }

    private static void demoLifecycleAndClose() {
        System.out.println();
        System.out.println("[4] 关闭容器：逆序销毁 + 幂等 + 关闭后拒绝获取");
        Tracked.constructions = 0;
        Tracked.inits = 0;
        Tracked.destroys = 0;

        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("a", Tracked.class, ScopeType.SINGLETON);
        ctx.register("b", Tracked.class, ScopeType.SINGLETON);
        ctx.start();
        ctx.getBean("a");
        ctx.getBean("b");
        System.out.println("    初始化次数 = " + Tracked.inits + "，已登记单例 = " + ctx.initializedSingletonCount());
        ctx.close();
        System.out.println("    第一次 close 后销毁次数 = " + Tracked.destroys);
        ctx.close();
        System.out.println("    第二次 close 后销毁次数 = " + Tracked.destroys + "（幂等）");
        System.out.println("    关闭后状态 = " + ctx.state() + "（" + ContainerState.CLOSED.description() + "）");
        try {
            ctx.getBean("a");
        } catch (RuntimeException e) {
            System.out.println("    关闭后 getBean → " + e.getClass().getSimpleName());
            System.out.println("           " + firstLine(e.getMessage()));
        }
    }

    private static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int idx = message.indexOf('。');
        String line = idx > 0 ? message.substring(0, idx + 1) : message;
        return line.length() > 90 ? line.substring(0, 90) + "…" : line;
    }
}
