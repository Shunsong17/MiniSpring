package edu.course.minispring;

/**
 * Bean 的作用域类型。
 *
 * <p>作用域决定“同一个 Bean 名称每次请求是否返回同一个对象”，
 * 与 GoF 的单例模式不是同一概念：这里指的是容器内的对象复用策略。</p>
 */
public enum ScopeType {

    /** 容器内同一名称只创建一个对象，后续请求复用该对象（若被增强则复用同一代理）。 */
    SINGLETON,

    /** 每次请求都创建一个新的目标对象，并重新完成依赖注入与初始化。 */
    PROTOTYPE
}
