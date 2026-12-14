package edu.course.minispring.scope;

import edu.course.minispring.ScopeType;

import java.util.function.Supplier;

/**
 * 作用域策略：把“同一次请求是否复用对象”的规则从工厂中抽出来。
 *
 * <p>这正是任务书第五章“框架 · 策略模式”的落点：singleton 与 prototype 的规则不同，
 * 若在工厂里写 if/else，新增作用域就要修改工厂；抽成接口后，容器只调用
 * {@link #get(String, Supplier)}，不关心具体规则。</p>
 */
public interface Scope {

    /** 该策略对应哪个作用域枚举值。 */
    ScopeType type();

    /**
     * 获取 Bean 的对外对象，必要时通过 creator 创建。
     *
     * <p>creator 抛异常时本方法必须原样传播且<strong>不得留下任何缓存</strong>
     * （任务书 4.2：创建失败的对象不能进入 singleton 缓存）。</p>
     *
     * @param beanName 注册名称
     * @param creator  真正创建并装配对象的回调
     */
    Object get(String beanName, Supplier<Object> creator);

    /** 移除缓存的对象（关闭容器时使用）；无缓存的作用域返回 null。 */
    default Object remove(String beanName) {
        return null;
    }

    /** 清空该作用域持有的全部引用。 */
    default void clear() {
        // 默认无缓存
    }
}
