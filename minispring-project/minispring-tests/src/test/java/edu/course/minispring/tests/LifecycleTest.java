package edu.course.minispring.tests;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.exception.BeanCreationException;
import edu.course.minispring.exception.BeanDestructionException;
import edu.course.minispring.tests.fixture.DestroyFailingBean;
import edu.course.minispring.tests.fixture.EventLog;
import edu.course.minispring.tests.fixture.InitFailingBean;
import edu.course.minispring.tests.fixture.LifecycleBeanOne;
import edu.course.minispring.tests.fixture.LifecycleBeanTwo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T08：@Init / @Destroy 的次数、逆序销毁、重复 close 的幂等性、销毁失败后的继续清理。
 */
@DisplayName("T08 生命周期回调与关闭语义")
class LifecycleTest {

    private MiniApplicationContext context;

    @BeforeEach
    void setUp() {
        EventLog.clear();
        context = new MiniApplicationContext();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("T08 初始化按获取顺序、销毁按逆序，且重复 close 不重复释放")
    void t08_initDestroyOrderAndIdempotentClose() {
        context.register("one", LifecycleBeanOne.class, ScopeType.SINGLETON);
        context.register("two", LifecycleBeanTwo.class, ScopeType.SINGLETON);
        context.start();

        context.getBean("one");
        context.getBean("two");

        assertEquals(List.of("init-one", "init-two"), EventLog.snapshot(),
                "初始化应按实际创建完成的顺序执行");

        context.close();

        assertEquals(List.of("init-one", "init-two", "destroy-two", "destroy-one"), EventLog.snapshot(),
                "销毁必须按初始化完成顺序的逆序执行");
        assertEquals(0, context.initializedSingletonCount(), "关闭后销毁计划应被清空");

        context.close();
        assertEquals(4, EventLog.snapshot().size(), "重复 close 不得再次触发 @Destroy");
    }

    @Test
    @DisplayName("T08 某个 @Destroy 抛异常后仍继续清理其余单例，并汇总报告")
    void t08_destroyFailureContinuesAndReports() {
        context.register("two", LifecycleBeanTwo.class, ScopeType.SINGLETON);
        context.register("failing", DestroyFailingBean.class, ScopeType.SINGLETON);
        context.start();

        context.getBean("two");
        context.getBean("failing");

        BeanDestructionException exception =
                assertThrows(BeanDestructionException.class, context::close);

        assertEquals(List.of("init-two", "init-failing", "destroy-failing", "destroy-two"),
                EventLog.snapshot(),
                "失败的 @Destroy 之后，其余单例仍须按逆序清理");
        assertTrue(exception.getMessage().contains("DestroyFailingBean"), exception.getMessage());
        assertInstanceOf(IllegalStateException.class, exception.getCause(),
                "汇总异常应保留原始失败原因");
    }

    @Test
    @DisplayName("T08 初始化失败的对象不进入销毁计划")
    void t08_initFailureExcludedFromDestroyPlan() {
        context.register("broken", InitFailingBean.class, ScopeType.SINGLETON);
        context.start();

        BeanCreationException creation =
                assertThrows(BeanCreationException.class, () -> context.getBean("broken"));
        assertInstanceOf(IllegalStateException.class, creation.getCause());

        context.close();

        assertEquals(List.of("init-broken"), EventLog.snapshot(),
                "初始化失败的对象不应被登记为“已成功初始化”，因此关闭时不能调用它的 @Destroy");
        assertEquals(0, context.initializedSingletonCount());
    }
}
