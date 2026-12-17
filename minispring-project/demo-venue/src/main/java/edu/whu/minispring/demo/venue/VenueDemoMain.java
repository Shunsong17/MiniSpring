package edu.whu.minispring.demo.venue;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;

/**
 * 场地登记演示入口：用真实的 MiniSpring 容器装配并运行任务书 6.1 的验收场景。
 *
 * <pre>
 *   java -cp "minispring-core/target/classes;demo-venue/target/classes" \
 *        edu.whu.minispring.demo.venue.VenueDemoMain
 * </pre>
 */
public final class VenueDemoMain {

    private VenueDemoMain() {
    }

    public static void main(String[] args) {
        System.out.println("MiniSpring 场地登记演示（A 容器 + B 代理 + C 业务）");
        System.out.println("========================================================");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);

            System.out.println("1) 已注册定义: " + ctx.definitions());
            ctx.start();
            System.out.println("   start() 后已初始化单例数: " + ctx.initializedSingletonCount()
                    + "（注册只存定义，启动不预创建）");

            VenueOperations service = ctx.getBean(VenueOperations.class);
            System.out.println("2) 对外对象类型: " + service.getClass().getTypeName()
                    + "（JDK 接口代理）");

            String receipt = service.reserve("A-801", "教学楼 201", "小林");
            System.out.println("3) reserve(\"A-801\", \"教学楼 201\", \"小林\") 回执: " + receipt);
            System.out.println("   getRegisteredCount(): " + service.getRegisteredCount());

            VenueStore store = ctx.getBean(VenueStore.class);
            EmailNoticeSender email = ctx.getBean(EmailNoticeSender.class);
            CampusNoticeSender campus = ctx.getBean(CampusNoticeSender.class);
            System.out.println("4) 存储记录: " + store.records());
            System.out.println("   邮件通知: " + email.sent());
            System.out.println("   校园通知: " + campus.sent() + "（已注册但未被 @Qualifier(\"emailNotice\") 选中）");
            System.out.println("5) 统计快照: " + ctx.getBeanAccessStats().describe());

            try {
                ctx.getBean(VenueService.class);
            } catch (RuntimeException e) {
                System.out.println("6) 按实现类请求已代理 Bean: " + e.getClass().getSimpleName());
                System.out.println("   " + e.getMessage());
            }
            System.out.println("7) 统计快照（含一次失败）: " + ctx.getBeanAccessStats().describe());
        }
    }
}
