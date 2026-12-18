package edu.course.minispring.spi;

/**
 * 默认增强器：什么都不做，返回目标对象本身。
 *
 * <p>需要关闭 AOP 时，通过完整构造器显式传入它，因此“不做 AOP”仍是一个合法配置：
 * 框架内核可以独立成立，AOP 是叠加在创建流程末端的能力，而不是容器的前置条件。</p>
 */
public final class NoopBeanEnhancer implements BeanEnhancer {

    public static final NoopBeanEnhancer INSTANCE = new NoopBeanEnhancer();

    private NoopBeanEnhancer() {
    }

    @Override
    public Object enhance(BeanDescriptor descriptor, Object target) {
        return target;
    }
}
