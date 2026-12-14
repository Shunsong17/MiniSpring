package edu.course.minispring.tests;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.exception.CircularDependencyException;
import edu.course.minispring.tests.fixture.CycleA;
import edu.course.minispring.tests.fixture.CycleB;
import edu.course.minispring.tests.fixture.SingletonProbe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T07：A → B → A 构造器循环依赖必须报出完整路径，并且创建标记在失败后复位。
 *
 * <p>“复位”这一点容易被忽略但很关键：如果失败后不移除创建路径上的标记，
 * 容器会认为这些 Bean 永远处于“创建中”，后续任何一次获取都会误报循环依赖或死锁。
 * 因此本测试在失败之后继续获取一个无关 Bean，并再次触发循环，确认行为稳定可重复。</p>
 */
@DisplayName("T07 构造器循环依赖检测与创建标记复位")
class CircularDependencyTest {

    private MiniApplicationContext context;

    @BeforeEach
    void setUp() {
        SingletonProbe.reset();
        context = new MiniApplicationContext();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("T07 A→B→A 报出完整路径，失败后容器仍可继续工作")
    void t07_circularDependencyReportsPathAndResetsMarkers() {
        context.register("cycleA", CycleA.class, ScopeType.SINGLETON);
        context.register("cycleB", CycleB.class, ScopeType.SINGLETON);
        context.register("probe", SingletonProbe.class, ScopeType.SINGLETON);
        context.start();

        CircularDependencyException exception =
                assertThrows(CircularDependencyException.class, () -> context.getBean("cycleA"));

        assertEquals("cycleA -> cycleB -> cycleA", exception.path(), "应给出完整的创建路径");
        assertTrue(exception.getMessage().contains("cycleA -> cycleB -> cycleA"));
        assertTrue(exception.getMessage().contains("不自动解决"), "应说明框架只检测不自动解决");

        // 创建标记复位：失败的环不影响其他 Bean 的正常创建
        assertNotNull(context.getBean("probe"), "循环依赖失败后仍应能创建无关的 Bean");
        assertEquals(1, SingletonProbe.CONSTRUCTIONS.get());

        // 再次触发同一环，错误类型与路径保持一致（说明标记没有残留）
        CircularDependencyException again =
                assertThrows(CircularDependencyException.class, () -> context.getBean("cycleA"));
        assertEquals("cycleA -> cycleB -> cycleA", again.path());
    }
}
