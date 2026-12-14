package edu.course.minispring.tests;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.beans.ContainerState;
import edu.course.minispring.exception.BeanRegistrationException;
import edu.course.minispring.exception.ContainerStateException;
import edu.course.minispring.exception.NoSuchBeanException;
import edu.course.minispring.tests.fixture.GreetingService;
import edu.course.minispring.tests.fixture.ReportService;
import edu.course.minispring.tests.fixture.SmsNotifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 异常测试：重复注册（异常测试①）、关闭后获取（异常测试②），以及另外两条状态机与缺失依赖场景。
 *
 * <p>任务书第七章要求至少两项异常测试；本类覆盖四项。所有断言都检查异常类型与消息内容，
 * 不依赖控制台输出。</p>
 */
@DisplayName("异常路径：重复注册、状态机、缺失依赖")
class ContainerFailureTest {

    private MiniApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new MiniApplicationContext();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("异常① 重复注册同名 Bean 立即报错且不覆盖原定义")
    void duplicateRegistrationRejected() {
        context.register("greeting", GreetingService.class, ScopeType.SINGLETON);

        BeanRegistrationException exception = assertThrows(BeanRegistrationException.class,
                () -> context.register("greeting", SmsNotifier.class, ScopeType.SINGLETON));

        assertTrue(exception.getMessage().contains("greeting"), exception.getMessage());
        assertTrue(exception.getMessage().contains("重复"), exception.getMessage());

        // 原定义未被覆盖：按名称仍能取到 GreetingService 类型的对象
        context.start();
        assertEquals(GreetingService.class, context.getBean("greeting").getClass());
    }

    @Test
    @DisplayName("异常② 关闭容器后 getBean 被拒绝")
    void getBeanAfterCloseRejected() {
        context.register("greeting", GreetingService.class, ScopeType.SINGLETON);
        context.start();
        context.close();

        ContainerStateException exception = assertThrows(ContainerStateException.class,
                () -> context.getBean("greeting"));

        assertTrue(exception.getMessage().contains("已关闭"), exception.getMessage());
        assertEquals(ContainerState.CLOSED, context.state());
    }

    @Test
    @DisplayName("start() 之后不再允许注册")
    void registerAfterStartRejected() {
        context.start();

        ContainerStateException exception = assertThrows(ContainerStateException.class,
                () -> context.register("late", GreetingService.class, ScopeType.SINGLETON));

        assertTrue(exception.getMessage().contains("启动") || exception.getMessage().contains("状态"),
                exception.getMessage());
    }

    @Test
    @DisplayName("未 start() 之前不允许 getBean")
    void getBeanBeforeStartRejected() {
        context.register("greeting", GreetingService.class, ScopeType.SINGLETON);

        assertThrows(ContainerStateException.class, () -> context.getBean("greeting"));
    }

    @Test
    @DisplayName("缺失依赖报缺失，而不是注入 null")
    void missingDependencyReportedInsteadOfNull() {
        // 只注册使用者，不注册它需要的 Repository
        context.register("reportService", ReportService.class, ScopeType.SINGLETON);
        context.start();

        NoSuchBeanException exception =
                assertThrows(NoSuchBeanException.class, () -> context.getBean("reportService"));

        assertTrue(exception.getMessage().contains("Repository"), exception.getMessage());
        assertTrue(exception.getMessage().contains("显式注册"),
                "缺失消息应说明依赖必须显式注册：" + exception.getMessage());
    }
}
