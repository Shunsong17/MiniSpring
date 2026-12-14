package edu.course.minispring.factory;

/**
 * BeanFactory 的装饰器接口：在容器启动时决定“对外获取走哪条链路”。
 *
 * <p>成员 A 只提供这个接缝与默认的恒等实现；成员 B 的 MetricsBeanFactory 通过它接入，
 * 无需修改容器任何一行代码（任务书 4.5、第五章“装饰器模式”）。</p>
 *
 * <p>必须在 {@code start()} 之前传入：启动之后再替换获取链路，会让已经缓存的单例与
 * 新的装饰层不一致。</p>
 */
@FunctionalInterface
public interface BeanFactoryDecorator {

    /**
     * 包装真实的工厂。
     *
     * @param delegate 默认工厂（查找、创建、作用域、生命周期）
     * @return 对外使用的工厂，通常是包装了 delegate 的装饰器
     */
    BeanFactory decorate(BeanFactory delegate);

    /** 默认：不装饰，直接使用默认工厂。 */
    static BeanFactoryDecorator identity() {
        return delegate -> delegate;
    }
}
