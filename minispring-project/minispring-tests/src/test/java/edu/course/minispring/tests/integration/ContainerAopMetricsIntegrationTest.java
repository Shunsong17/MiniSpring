package edu.course.minispring.tests.integration;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.annotation.Monitored;
import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;
import edu.course.minispring.aop.JdkProxyBeanEnhancer;
import edu.course.minispring.exception.BeanCreationException;
import edu.course.minispring.exception.BeanTypeMismatchException;
import edu.course.minispring.exception.ContainerStateException;
import edu.course.minispring.exception.NoSuchBeanException;
import edu.course.minispring.metrics.BeanAccessStats;
import edu.course.minispring.tests.fixture.Greeting;
import edu.course.minispring.tests.fixture.InMemoryRepository;
import edu.course.minispring.tests.fixture.ReportService;
import edu.course.minispring.tests.fixture.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实容器上的 AOP 与统计集成测试（B 的接入契约中 T11—T13 的“正式容器”验收项）。
 *
 * <p>与 {@code tests.aop} 下的独立边界测试不同，这里使用 {@link MiniApplicationContext}
 * 完成注册、构造器注入、代理装配与统计装饰，证明三条接缝确实在同一运行时合在一起：</p>
 * <ul>
 *   <li>依赖由构造器注入时拿到的是接口代理；</li>
 *   <li>对外 getBean 经过统计装饰器，内部递归解析不计数；</li>
 *   <li>关闭后的失败请求也计入失败（统计边界不被状态校验短路）。</li>
 * </ul>
 */
@DisplayName("真实容器集成：AOP 注入、拦截器与访问统计（T11—T13）")
class ContainerAopMetricsIntegrationTest {

    // ------------------------------------------------------------------
    // 测试替身
    // ------------------------------------------------------------------

    /** 标注了 @Monitored 的业务实现，实现业务接口 Greeting，因而可被 JDK 代理。 */
    public static class MonitoredGreeting implements Greeting {

        static final AtomicInteger CALLS = new AtomicInteger();

        public MonitoredGreeting() {
        }

        @Override
        @Monitored
        public String greet(String name) {
            CALLS.incrementAndGet();
            return "hello, " + name;
        }
    }

    /** 依赖业务接口的调用方：构造器注入后应拿到代理，而不是目标对象。 */
    public static class GreetingClient {

        private final Greeting greeting;

        public GreetingClient(Greeting greeting) {
            this.greeting = greeting;
        }

        public Greeting greeting() {
            return greeting;
        }

        public String run(String name) {
            return greeting.greet(name);
        }
    }

    /** 标注 @Monitored 却没有业务接口：JDK 代理无法创建，应得到清晰异常。 */
    public static class NoInterfaceMonitored {

        public NoInterfaceMonitored() {
        }

        @Monitored
        public void run() {
        }
    }

    /** 带生命周期的受监控 Bean：@Destroy 应在目标对象上执行。 */
    public static class MonitoredLifecycle implements Greeting {

        static final AtomicInteger INITS = new AtomicInteger();
        static final AtomicInteger DESTROYS = new AtomicInteger();

        public MonitoredLifecycle() {
        }

        @Init
        public void init() {
            INITS.incrementAndGet();
        }

        @Destroy
        public void destroy() {
            DESTROYS.incrementAndGet();
        }

        @Override
        @Monitored
        public String greet(String name) {
            return "hi, " + name;
        }
    }

    @BeforeEach
    void resetCounters() {
        MonitoredGreeting.CALLS.set(0);
        MonitoredLifecycle.INITS.set(0);
        MonitoredLifecycle.DESTROYS.set(0);
    }

    // ------------------------------------------------------------------
    // T11：真实容器注入代理 + 拦截器链
    // ------------------------------------------------------------------

    @Test
    @DisplayName("T11 构造器注入得到接口代理，调用经过固定顺序的两层拦截器")
    void t11_containerInjectsInterfaceProxyAndRunsInterceptorChain() {
        List<String> trace = new ArrayList<>();
        try (MiniApplicationContext ctx = new MiniApplicationContext(new JdkProxyBeanEnhancer(trace::add))) {
            ctx.register("greeter", MonitoredGreeting.class, ScopeType.SINGLETON);
            ctx.register("client", GreetingClient.class, ScopeType.SINGLETON);
            ctx.start();

            GreetingClient client = ctx.getBean(GreetingClient.class);

            assertTrue(Proxy.isProxyClass(client.greeting().getClass()),
                    "构造器注入的依赖应是 JDK 代理对象");
            assertEquals("hello, 小林", client.run("小林"));
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace,
                    "日志在外、计时在内，目标实现只执行一次");
            assertEquals(1, MonitoredGreeting.CALLS.get(), "目标方法只应执行一次");

            assertEquals(new BeanAccessStats(1, 1, 0), ctx.getBeanAccessStats(),
                    "只对外获取一次 client；内部为它解析 greeter 不计数");
        }
    }

    @Test
    @DisplayName("T11 按实现类请求已代理 Bean 时，得到提示业务接口的可读类型错误")
    void t11_requestingImplementationClassOfProxyIsRejected() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("greeter", MonitoredGreeting.class, ScopeType.SINGLETON);
            ctx.start();

            BeanTypeMismatchException error = assertThrows(BeanTypeMismatchException.class,
                    () -> ctx.getBean(MonitoredGreeting.class));

            assertTrue(error.getMessage().contains("接口"), error.getMessage());
            assertTrue(error.getMessage().contains(MonitoredGreeting.class.getName()), error.getMessage());
            assertEquals(new BeanAccessStats(1, 0, 1), ctx.getBeanAccessStats(),
                    "这次失败的对外请求应计入 failedRequests");
        }
    }

    @Test
    @DisplayName("T11 无接口却标注 @Monitored：失败信息明确指向业务接口")
    void t11_monitoredClassWithoutInterfaceFailsClearly() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("noInterface", NoInterfaceMonitored.class, ScopeType.SINGLETON);
            ctx.start();

            BeanCreationException error = assertThrows(BeanCreationException.class,
                    () -> ctx.getBean("noInterface"));

            assertTrue(error.getMessage().contains("业务接口"), error.getMessage());
            assertTrue(error.getMessage().contains(NoInterfaceMonitored.class.getName()), error.getMessage());
        }
    }

    @Test
    @DisplayName("T11 受监控单例的 @Destroy 在目标对象上执行，关闭时不经过代理")
    void t11_destroyRunsOnTargetNotProxy() {
        List<String> trace = new ArrayList<>();
        try (MiniApplicationContext ctx = new MiniApplicationContext(new JdkProxyBeanEnhancer(trace::add))) {
            ctx.register("lifecycle", MonitoredLifecycle.class, ScopeType.SINGLETON);
            ctx.start();

            Greeting greeter = ctx.getBean(Greeting.class);
            assertTrue(Proxy.isProxyClass(greeter.getClass()));
            assertEquals("hi, 阿周", greeter.greet("阿周"));
            assertEquals(1, MonitoredLifecycle.INITS.get());

            ctx.close();

            assertEquals(1, MonitoredLifecycle.DESTROYS.get(), "@Destroy 应执行一次");
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace,
                    "关闭时不应产生方法调用拦截器轨迹，说明销毁发生在目标对象上");
        }
    }

    // ------------------------------------------------------------------
    // T12：容器对外统计
    // ------------------------------------------------------------------

    @Test
    @DisplayName("T12 容器对外统计：两次成功一次失败，异常原样传播且快照不可变")
    void t12_contextCountsSuccessesAndFailures() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("greeter", MonitoredGreeting.class, ScopeType.SINGLETON);
            ctx.start();

            BeanAccessStats initial = ctx.getBeanAccessStats();
            ctx.getBean("greeter");
            ctx.getBean(Greeting.class);
            NoSuchBeanException error = assertThrows(NoSuchBeanException.class,
                    () -> ctx.getBean("notRegistered"));

            assertEquals(new BeanAccessStats(3, 2, 1), ctx.getBeanAccessStats());
            assertEquals(new BeanAccessStats(0, 0, 0), initial, "先前快照不应被后续请求修改");
            assertThrows(NoSuchBeanException.class, () -> ctx.getBean(String.class));
            assertEquals(new BeanAccessStats(4, 2, 2), ctx.getBeanAccessStats(),
                    "按类型失败同样计一次失败");
            assertTrue(error.getMessage().contains("notRegistered"), error.getMessage());
        }
    }

    @Test
    @DisplayName("关闭后的 getBean 失败也计入统计，且容器仍拒绝访问")
    void closedRequestIsCountedAsFailure() {
        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("greeter", MonitoredGreeting.class, ScopeType.SINGLETON);
        ctx.start();
        ctx.close();

        assertThrows(ContainerStateException.class, () -> ctx.getBean("greeter"));

        assertEquals(new BeanAccessStats(1, 0, 1), ctx.getBeanAccessStats(),
                "状态校验在被装饰链路内部，关闭后的失败不会被漏计");
        ctx.close();
        assertEquals(new BeanAccessStats(1, 0, 1), ctx.getBeanAccessStats(),
                "重复 close 幂等，不改变计数");
    }

    // ------------------------------------------------------------------
    // T13：内部递归不计数 + 代理身份
    // ------------------------------------------------------------------

    @Test
    @DisplayName("T13 一次外部获取引发内部递归创建，统计仍只记一次")
    void t13_recursiveConstructionCountsOnlyExternalRequest() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("repository", InMemoryRepository.class, ScopeType.SINGLETON);
            ctx.register("reportService", ReportService.class, ScopeType.SINGLETON);
            ctx.start();

            ReportService report = ctx.getBean(ReportService.class);

            assertEquals("report over in-memory", report.describe());
            assertEquals(new BeanAccessStats(1, 1, 0), ctx.getBeanAccessStats(),
                    "内部为 reportService 解析 repository 不经过统计装饰器");
        }
    }

    @Test
    @DisplayName("T13 容器返回的 singleton 代理身份稳定，prototype 每次新建，业务调用不计数")
    void t13_proxyIdentityAndBusinessCallsDoNotCount() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("singletonGreeting", MonitoredGreeting.class, ScopeType.SINGLETON);
            ctx.register("prototypeGreeting", MonitoredGreeting.class, ScopeType.PROTOTYPE);
            ctx.start();

            Object first = ctx.getBean("singletonGreeting");
            Object second = ctx.getBean("singletonGreeting");
            assertSame(first, second, "singleton 多次获取返回同一代理");
            assertTrue(Proxy.isProxyClass(first.getClass()));

            Object prototypeOne = ctx.getBean("prototypeGreeting");
            Object prototypeTwo = ctx.getBean("prototypeGreeting");
            assertNotSame(prototypeOne, prototypeTwo, "prototype 每次创建新的目标与代理");

            BeanAccessStats beforeBusinessCalls = ctx.getBeanAccessStats();
            ((Greeting) first).greet("一");
            ((Greeting) prototypeOne).greet("二");
            assertEquals(beforeBusinessCalls, ctx.getBeanAccessStats(),
                    "业务方法调用不产生 getBean 计数");
            assertEquals(new BeanAccessStats(4, 4, 0), ctx.getBeanAccessStats());
        }
    }
}
