package edu.course.minispring;

import edu.course.minispring.beans.BeanDefinition;
import edu.course.minispring.beans.ContainerState;
import edu.course.minispring.beans.DefaultBeanDefinitionRegistry;
import edu.course.minispring.exception.ContainerStateException;
import edu.course.minispring.exception.MiniSpringException;
import edu.course.minispring.factory.BeanFactory;
import edu.course.minispring.factory.BeanFactoryDecorator;
import edu.course.minispring.factory.DefaultBeanFactory;
import edu.course.minispring.lifecycle.LifecycleManager;
import edu.course.minispring.metrics.BeanAccessMetrics;
import edu.course.minispring.metrics.BeanAccessStats;
import edu.course.minispring.spi.BeanEnhancer;
import edu.course.minispring.spi.NoopBeanEnhancer;

import java.util.List;
import java.util.Objects;

/**
 * 容器外观：应用使用 MiniSpring 的唯一入口。
 *
 * <p>它把注册表、BeanFactory、作用域、生命周期、增强器与统计装饰器收在一处，
 * 让调用方不必逐个操作子系统（任务书第五章“框架 · 外观模式”）。典型用法：</p>
 *
 * <pre>{@code
 * try (MiniApplicationContext ctx = new MiniApplicationContext()) {
 *     ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
 *     ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
 *     ctx.start();
 *     VenueOperations service = ctx.getBean(VenueOperations.class);
 *     service.reserve("A-801", "教学楼201", "小林");
 * }
 * }</pre>
 *
 * <p>状态严格遵循 NEW → RUNNING → CLOSED：注册只允许在 NEW，获取只允许在 RUNNING，
 * close 之后一切拒绝（任务书 4.1）。</p>
 */
public final class MiniApplicationContext implements AutoCloseable {

    private final DefaultBeanDefinitionRegistry registry = new DefaultBeanDefinitionRegistry();
    private final LifecycleManager lifecycle = new LifecycleManager();
    private final BeanEnhancer enhancer;
    private final BeanFactoryDecorator decorator;

    private volatile ContainerState state = ContainerState.NEW;
    private DefaultBeanFactory defaultFactory;
    private BeanFactory beanFactory;

    /** 默认装配：不做 AOP 增强，不做统计装饰。 */
    public MiniApplicationContext() {
        this(NoopBeanEnhancer.INSTANCE, BeanFactoryDecorator.identity());
    }

    /** 仅装配增强器（成员 B 的 JDK 代理）：用于验证代理与拦截器链路。 */
    public MiniApplicationContext(BeanEnhancer enhancer) {
        this(enhancer, BeanFactoryDecorator.identity());
    }

    /**
     * 完整装配。
     *
     * @param enhancer  对象增强器，{@code null} 时退化为不增强
     * @param decorator 获取链路的装饰器，{@code null} 时退化为不装饰
     */
    public MiniApplicationContext(BeanEnhancer enhancer, BeanFactoryDecorator decorator) {
        this.enhancer = enhancer != null ? enhancer : NoopBeanEnhancer.INSTANCE;
        this.decorator = decorator != null ? decorator : BeanFactoryDecorator.identity();
    }

    // ------------------------------------------------------------------
    // 注册
    // ------------------------------------------------------------------

    /**
     * 注册一个 Bean 定义：只保存元数据，不创建对象（任务书 3.1）。
     *
     * @throws ContainerStateException 容器已不是 NEW 状态
     * @throws edu.course.minispring.exception.BeanRegistrationException 名称重复
     */
    public synchronized void register(String name, Class<?> implementationClass, ScopeType scope) {
        requireState(ContainerState.NEW, "register");
        registry.register(new BeanDefinition(name, implementationClass, scope));
    }

    /** 便捷重载：以 singleton 作用域注册。 */
    public synchronized void register(String name, Class<?> implementationClass) {
        register(name, implementationClass, ScopeType.SINGLETON);
    }

    // ------------------------------------------------------------------
    // 启动
    // ------------------------------------------------------------------

    /**
     * 使容器进入 RUNNING：构建默认工厂并套上装饰器。
     *
     * <p>启动阶段不预先创建任何 singleton——任务书 4.1 要求按需创建，
     * 第一次对外获取或为其他 Bean 解析依赖时才真正实例化。</p>
     */
    public synchronized void start() {
        if (state == ContainerState.RUNNING) {
            throw new ContainerStateException("容器已经启动，不能重复调用 start()。");
        }
        requireState(ContainerState.NEW, "start");
        DefaultBeanFactory factory = new DefaultBeanFactory(registry, enhancer, lifecycle);
        BeanFactory decorated = decorator.decorate(factory);
        if (decorated == null) {
            throw new MiniSpringException("BeanFactoryDecorator 返回了 null；不需要装饰时应返回 delegate 本身。");
        }
        this.defaultFactory = factory;
        this.beanFactory = decorated;
        this.state = ContainerState.RUNNING;
    }

    // ------------------------------------------------------------------
    // 获取
    // ------------------------------------------------------------------

    /** 按名称获取对外对象；请求经装饰器链路。 */
    public Object getBean(String name) {
        return runningFactory().getBean(name);
    }

    /** 按类型获取唯一 Bean 的对外对象；请求经装饰器链路。 */
    public <T> T getBean(Class<T> requiredType) {
        return runningFactory().getBean(requiredType);
    }

    /**
     * 返回访问统计快照（任务书 4.5）。
     *
     * <p>统计能力由装饰器提供：未装配 MetricsBeanFactory 时返回零值快照，
     * 而不是报错——这让“不用统计”的配置依然是一个合法容器。</p>
     */
    public BeanAccessStats getBeanAccessStats() {
        BeanFactory factory = runningFactory();
        if (factory instanceof BeanAccessMetrics metrics) {
            return metrics.snapshot();
        }
        return BeanAccessStats.empty();
    }

    // ------------------------------------------------------------------
    // 关闭
    // ------------------------------------------------------------------

    /**
     * 关闭容器：逆序销毁已初始化的单例，释放引用。可重复调用，实际清理只发生一次。
     *
     * @throws edu.course.minispring.exception.BeanDestructionException 存在失败的 @Destroy
     */
    @Override
    public synchronized void close() {
        if (state == ContainerState.CLOSED) {
            return;
        }
        try {
            if (state == ContainerState.RUNNING && defaultFactory != null) {
                defaultFactory.destroySingletons();
            }
        } finally {
            state = ContainerState.CLOSED;
            beanFactory = null;
            defaultFactory = null;
        }
    }

    // ------------------------------------------------------------------
    // 诊断
    // ------------------------------------------------------------------

    public ContainerState state() {
        return state;
    }

    public boolean isRunning() {
        return state == ContainerState.RUNNING;
    }

    /** 已注册的定义（只读），用于诊断与设计文档中的结构说明。 */
    public List<BeanDefinition> definitions() {
        return registry.definitions();
    }

    /** 已成功初始化的单例目标数量，用于观察“按需创建”是否生效。 */
    public int initializedSingletonCount() {
        return lifecycle.initializedCount();
    }

    private BeanFactory runningFactory() {
        BeanFactory factory = beanFactory;
        if (factory == null) {
            throw new ContainerStateException("容器当前状态为 " + state.description()
                    + "，不能获取 Bean。请先调用 start()；若已 close()，容器不再接受任何请求。");
        }
        return factory;
    }

    private void requireState(ContainerState expected, String action) {
        if (state != expected) {
            throw new ContainerStateException("容器当前状态为 " + state.description()
                    + "，" + action + "() 只允许在 " + expected.description() + " 状态执行。"
                    + "（register 只能在 start 之前，close 之后不再接受注册与获取）");
        }
    }
}
