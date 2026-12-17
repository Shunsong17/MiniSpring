package edu.whu.minispring.demo.venue;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.aop.JdkProxyBeanEnhancer;
import edu.course.minispring.exception.BeanTypeMismatchException;
import edu.course.minispring.exception.NoSuchBeanException;
import edu.course.minispring.metrics.BeanAccessStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T14 的真实容器验收：用 {@link MiniApplicationContext} 装配场地登记业务。
 *
 * <p>覆盖 B 接入契约中的 T14 容器部分：显式注册 → 构造器注入（@Qualifier 选择邮件通知）
 * → 接口代理与拦截器链 → 业务断言 → 统计口径。</p>
 */
@DisplayName("T14 真实容器装配场地登记：@Qualifier、接口代理与统计")
class VenueContainerIntegrationTest {

    @Test
    @DisplayName("T14 容器按 @Qualifier(\"emailNotice\") 注入邮件通知，reserve 经代理执行")
    void t14_containerAssemblesVenueWithQualifierAndProxy() {
        List<String> trace = new ArrayList<>();
        try (MiniApplicationContext ctx = new MiniApplicationContext(new JdkProxyBeanEnhancer(trace::add))) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
            ctx.start();

            VenueOperations service = ctx.getBean(VenueOperations.class);
            assertTrue(Proxy.isProxyClass(service.getClass()), "对外对象应是 JDK 接口代理");

            String receipt = service.reserve("A-801", "教学楼 201", "小林");

            assertEquals("场地已登记:A-801:教学楼 201", receipt);
            assertEquals(1, service.getRegisteredCount());

            VenueStore store = ctx.getBean(VenueStore.class);
            assertEquals(List.of("A-801:教学楼 201"), store.records());

            EmailNoticeSender email = ctx.getBean(EmailNoticeSender.class);
            CampusNoticeSender campus = ctx.getBean(CampusNoticeSender.class);
            assertEquals(List.of(new RecordingNoticeSender.Notice("小林", receipt)), email.sent(),
                    "两个通知实现都注册时，@Qualifier(\"emailNotice\") 必须选中邮件通知");
            assertTrue(campus.sent().isEmpty(), "校园通知不应被注入到 VenueService");

            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace,
                    "@Monitored 的 reserve 应经过日志外层、计时内层");
            assertEquals(new BeanAccessStats(4, 4, 0), ctx.getBeanAccessStats(),
                    "只统计四次对外 getBean；业务方法调用不计数");
        }
    }

    @Test
    @DisplayName("T14 按实现类请求已代理的 VenueService，报提示业务接口的类型错误")
    void t14_implementationClassRequestIsRejected() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
            ctx.start();

            ctx.getBean(VenueOperations.class);
            BeanTypeMismatchException error = assertThrows(BeanTypeMismatchException.class,
                    () -> ctx.getBean(VenueService.class));

            assertTrue(error.getMessage().contains("接口"), error.getMessage());
            assertEquals(new BeanAccessStats(2, 1, 1), ctx.getBeanAccessStats());
        }
    }

    @Test
    @DisplayName("T14 @Qualifier 指向的名称未注册：报缺失而不是换用其他通知实现")
    void t14_missingQualifiedNameFailsInsteadOfFallback() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
            ctx.start();

            NoSuchBeanException error = assertThrows(NoSuchBeanException.class,
                    () -> ctx.getBean(VenueOperations.class));

            assertTrue(error.getMessage().contains("emailNotice"), error.getMessage());
            assertEquals(new BeanAccessStats(1, 0, 1), ctx.getBeanAccessStats());
        }
    }
}
