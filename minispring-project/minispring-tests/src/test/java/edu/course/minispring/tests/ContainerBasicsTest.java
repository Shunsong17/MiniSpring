package edu.course.minispring.tests;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.tests.fixture.Greeting;
import edu.course.minispring.tests.fixture.GreetingService;
import edu.course.minispring.tests.fixture.PrototypeProbe;
import edu.course.minispring.tests.fixture.SingletonProbe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * T01—T03：注册与查找、singleton / prototype 的对象身份。
 *
 * <p>这三项验证的是容器最核心的语义：显式注册后可按名称与业务接口类型取出对象；
 * singleton 复用同一个对外对象；prototype 每次新建。它们不涉及 AOP 与统计，
 * 因此可以在框架内核单独跑通（任务书第七章“业务示例跑通不能代替框架测试”）。</p>
 */
@DisplayName("T01—T03 注册、获取与作用域语义")
class ContainerBasicsTest {

    private MiniApplicationContext context;

    @BeforeEach
    void setUp() {
        SingletonProbe.reset();
        PrototypeProbe.reset();
        context = new MiniApplicationContext();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("T01 注册后可按名称与业务接口类型获取")
    void t01_registerThenGetByNameAndInterfaceType() {
        context.register("greeting", GreetingService.class, ScopeType.SINGLETON);
        context.start();

        Object byName = context.getBean("greeting");
        Greeting byType = context.getBean(Greeting.class);

        assertInstanceOf(Greeting.class, byName);
        assertEquals("hello, 小林", byType.greet("小林"));
        assertSame(byName, byType, "同一 singleton 经名称与类型两条路径应返回同一个对外对象");
    }

    @Test
    @DisplayName("T02 singleton 两次获取为同一最终对外引用，构造与初始化各一次")
    void t02_singletonReturnsSameExposedObjectAndInitializesOnce() {
        context.register("probe", SingletonProbe.class, ScopeType.SINGLETON);
        context.start();

        Object first = context.getBean("probe");
        Object second = context.getBean("probe");

        assertSame(first, second);
        assertSame(first, context.getBean(SingletonProbe.class));
        assertEquals(1, SingletonProbe.CONSTRUCTIONS.get(), "singleton 只应构造一次");
        assertEquals(1, SingletonProbe.INITS.get(), "singleton 只应初始化一次");
        assertEquals(1, context.initializedSingletonCount(), "容器应只记录一个已初始化的单例目标");

        context.close();
        assertEquals(1, SingletonProbe.DESTROYS.get(), "关闭容器应销毁该单例一次");
    }

    @Test
    @DisplayName("T03 prototype 两次获取为不同实例，各执行一次初始化，容器不销毁")
    void t03_prototypeCreatesNewInstanceEachTime() {
        context.register("prototypeProbe", PrototypeProbe.class, ScopeType.PROTOTYPE);
        context.start();

        PrototypeProbe first = (PrototypeProbe) context.getBean("prototypeProbe");
        PrototypeProbe second = (PrototypeProbe) context.getBean("prototypeProbe");

        assertNotSame(first, second);
        assertEquals(1, first.sequence());
        assertEquals(2, second.sequence());
        assertEquals(2, PrototypeProbe.CONSTRUCTIONS.get());
        assertEquals(2, PrototypeProbe.INITS.get(), "每个 prototype 实例都应执行一次 @Init");
        assertEquals(0, context.initializedSingletonCount(), "prototype 不进入单例销毁计划");

        context.close();
        assertEquals(0, PrototypeProbe.DESTROYS.get(), "prototype 不由容器自动销毁");
    }
}
