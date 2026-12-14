package edu.course.minispring.exception;

/**
 * @Init / @Destroy 标注的方法签名不符合约定时抛出（任务书 4.3）。
 *
 * <p>约定为 public、无参、返回 void。静态方法同样拒绝：生命周期回调应由容器在
 * 具体实例上调用，静态方法无法体现“哪个对象被初始化/销毁”。</p>
 */
public class InvalidLifecycleMethodException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public InvalidLifecycleMethodException(String message) {
        super(message);
    }
}
