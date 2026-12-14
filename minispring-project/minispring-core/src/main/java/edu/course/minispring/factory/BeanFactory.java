package edu.course.minispring.factory;

/**
 * 统一的对象获取接口（任务书 4.5）。
 *
 * <p>它只有“取对象”两件事，因此可以被装饰：默认实现负责查找、创建、作用域与生命周期；
 * 统计装饰器（MetricsBeanFactory，成员 B）以组合方式实现同一接口，在不改动默认实现的前提下
 * 增加计数。容器只面向本接口编程，不感知具体实现。</p>
 */
public interface BeanFactory {

    /**
     * 按注册名称获取 Bean 的对外对象。
     *
     * @throws edu.course.minispring.exception.NoSuchBeanException 名称未注册
     */
    Object getBean(String name);

    /**
     * 按类型获取唯一 Bean 的对外对象（实现类可赋值关系）。
     *
     * @throws edu.course.minispring.exception.NoSuchBeanException     零候选
     * @throws edu.course.minispring.exception.AmbiguousBeanException  多候选
     * @throws edu.course.minispring.exception.BeanTypeMismatchException 对外对象类型不符（例如被代理后请求实现类）
     */
    <T> T getBean(Class<T> requiredType);
}
