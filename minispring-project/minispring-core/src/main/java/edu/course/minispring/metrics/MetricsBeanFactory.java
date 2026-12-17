package edu.course.minispring.metrics;

import edu.course.minispring.factory.BeanFactory;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Bean 获取统计装饰器（成员 B 的实现，接入 A 的 {@link BeanFactory} 装饰接缝）。
 *
 * <p>组合方式包装真实的 BeanFactory：每次对外 {@code getBean(String)} 或
 * {@code getBean(Class)} 恰好计一次；成功与失败分别累加，且异常原样传播。
 * 它不改变查找、创建、作用域、生命周期与代理行为——去掉这个装饰器，容器仍然完整工作。</p>
 *
 * <p>内部递归解析构造器依赖时走的是未被装饰的 {@code DefaultBeanFactory}，
 * 因此不会重复计数（任务书 4.5，T13）。按任务书约定只保证单线程统计。</p>
 */
public final class MetricsBeanFactory implements BeanFactory, BeanAccessMetrics {

    private final BeanFactory delegate;
    private long totalRequests;
    private long successfulRequests;
    private long failedRequests;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public Object getBean(String name) {
        return count(() -> delegate.getBean(name));
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        return count(() -> delegate.getBean(requiredType));
    }

    private <T> T count(Supplier<T> retrieval) {
        totalRequests++;
        boolean success = false;
        try {
            T bean = retrieval.get();
            success = true;
            return bean;
        } finally {
            if (success) {
                successfulRequests++;
            } else {
                failedRequests++;
            }
        }
    }

    @Override
    public BeanAccessStats snapshot() {
        return new BeanAccessStats(totalRequests, successfulRequests, failedRequests);
    }

    /** 与成员 B 阶段工程的调用名保持一致：读取快照不计入统计。 */
    public BeanAccessStats getBeanAccessStats() {
        return snapshot();
    }

    /** 被装饰的真实工厂；仅用于诊断与测试，不影响获取语义。 */
    public BeanFactory delegate() {
        return delegate;
    }
}
