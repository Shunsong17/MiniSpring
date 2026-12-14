package edu.course.minispring.beans;

import edu.course.minispring.ScopeType;

/**
 * Bean 定义：注册阶段保存的元数据，回答“哪些类需要纳入容器、它们叫什么、按什么作用域创建”。
 *
 * <p>它<strong>不</strong>持有对象实例。任务书 3.1 要求 register() 只记录定义，
 * 不能在注册时 new 出对象；创建时机由 BeanFactory 按需决定。把“定义”与“实例”
 * 分成两种数据，正是“发现/注册”和“创建/装配”职责分离的落点。</p>
 *
 * @param name                注册名称，容器内唯一
 * @param implementationClass 实现类，必须是具体类
 * @param scope               作用域
 */
public record BeanDefinition(String name, Class<?> implementationClass, ScopeType scope) {

    public BeanDefinition {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Bean 名称不能为空");
        }
        if (implementationClass == null) {
            throw new IllegalArgumentException("Bean '" + name + "' 的实现类不能为 null");
        }
        if (scope == null) {
            throw new IllegalArgumentException("Bean '" + name + "' 的作用域不能为 null");
        }
    }

    /**
     * 该定义对外可能暴露的类型。
     *
     * <p>未增强时由实现类直接暴露；被 AOP 增强后对外仅为接口类型，
     * 因此“按具体实现类请求已增强 Bean”必须报类型错误（任务书 4.4）。
     */
    public Class<?> exposedType() {
        return implementationClass;
    }

    public String describe() {
        return name + "(" + implementationClass.getName() + ", " + scope + ")";
    }
}
