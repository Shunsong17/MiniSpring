package edu.course.minispring.spi;

import edu.course.minispring.ScopeType;

/**
 * 传给增强器的 Bean 描述：增强器据此判断“是否增强、如何增强”，而不必窥探容器内部。
 *
 * <p>这是容器与 AOP 层之间唯一的契约数据，刻意保持极简——增强器不该依赖
 * BeanFactory、注册表或生命周期管理器。</p>
 *
 * @param name                注册名称
 * @param implementationClass 实现类（增强器据此读取 @Monitored 与接口列表）
 * @param scope               作用域
 */
public record BeanDescriptor(String name, Class<?> implementationClass, ScopeType scope) {
}
