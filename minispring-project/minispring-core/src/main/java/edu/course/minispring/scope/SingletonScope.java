package edu.course.minispring.scope;

import edu.course.minispring.ScopeType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 单例作用域：同一容器、同一名称，创建成功后始终返回同一个对外对象。
 *
 * <p>缓存的是“对外对象”（可能已被 AOP 增强为代理），因此两次 getBean 得到的是
 * 同一个代理引用（任务书 4.3、T02）。目标对象另行由生命周期管理器持有，
 * 两者不能混为一谈。</p>
 */
public final class SingletonScope implements Scope {

    private final Map<String, Object> exposedObjects = new LinkedHashMap<>();

    @Override
    public ScopeType type() {
        return ScopeType.SINGLETON;
    }

    @Override
    public synchronized Object get(String beanName, Supplier<Object> creator) {
        Object existing = exposedObjects.get(beanName);
        if (existing != null) {
            return existing;
        }
        // 先创建、后缓存：creator 抛异常时不会污染缓存（任务书 4.2）
        Object created = creator.get();
        exposedObjects.put(beanName, created);
        return created;
    }

    @Override
    public synchronized Object remove(String beanName) {
        return exposedObjects.remove(beanName);
    }

    @Override
    public synchronized void clear() {
        exposedObjects.clear();
    }

    /** 当前缓存的单例数量，供诊断与测试观察。 */
    public synchronized int size() {
        return exposedObjects.size();
    }
}
