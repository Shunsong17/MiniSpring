package edu.course.minispring.scope;

import edu.course.minispring.ScopeType;

import java.util.function.Supplier;

/**
 * 原型作用域：每次请求都通过 creator 新建目标对象并完成注入与初始化，容器不留引用。
 *
 * <p>因为容器不持有 prototype 实例，所以既不缓存也不负责销毁（任务书 4.3）：
 * 调用方拿到的对象生命周期由调用方自己管理。</p>
 */
public final class PrototypeScope implements Scope {

    @Override
    public ScopeType type() {
        return ScopeType.PROTOTYPE;
    }

    @Override
    public Object get(String beanName, Supplier<Object> creator) {
        return creator.get();
    }
}
