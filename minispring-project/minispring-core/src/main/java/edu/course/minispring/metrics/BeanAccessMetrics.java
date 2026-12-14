package edu.course.minispring.metrics;

/**
 * 能够提供访问统计快照的组件。
 *
 * <p>容器通过 {@code instanceof} 判断当前装配的 BeanFactory 是否具备统计能力：
 * 默认（未装配装饰器）返回零值快照，装配了 MetricsBeanFactory 之后返回真实计数。
 * 这样“统计”是可选能力，而<strong>不是</strong>容器获取 Bean 的必经逻辑，
 * 符合任务书 4.5“不得为引入装饰器而将 DefaultBeanFactory 变成空壳”。</p>
 */
public interface BeanAccessMetrics {

    /** 返回当前计数的只读快照。 */
    BeanAccessStats snapshot();
}
