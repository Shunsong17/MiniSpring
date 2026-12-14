package edu.course.minispring.spi;

/**
 * 对象增强器：容器创建并初始化目标对象后，询问“对外应该暴露什么对象”。
 *
 * <p>这是容器与 AOP 的接缝（成员 A 提供接口，成员 B 实现 JDK 代理）：</p>
 * <ul>
 *   <li>容器只调用 {@link #enhance}，拿回对外对象并缓存/注入；它不知道代理、拦截器、注解细节。</li>
 *   <li>返回 {@code target} 本身表示不增强；返回代理表示增强。</li>
 *   <li>无论是否增强，容器都保存<strong>目标对象</strong>用于执行 @Destroy。</li>
 * </ul>
 *
 * <p>这样“代理模式”的引入不会改动容器的创建、作用域、生命周期代码，符合任务书
 * “不修改业务方法即可增加增强”的要求。</p>
 */
public interface BeanEnhancer {

    /**
     * 返回该 Bean 的对外对象。
     *
     * @param descriptor 描述（名称、实现类、作用域）
     * @param target     已完成注入与初始化的目标对象
     * @return 对外对象；不增强时返回 target 本身
     */
    Object enhance(BeanDescriptor descriptor, Object target);

    /**
     * 判断某个对外对象是否是增强后的代理。
     *
     * <p>用于在“按具体实现类请求已增强 Bean”时给出清晰类型错误，
     * 而不是让调用方在后续强转时收到难以定位的 ClassCastException。</p>
     */
    default boolean isEnhanced(Object exposedObject, BeanDescriptor descriptor) {
        return false;
    }
}
