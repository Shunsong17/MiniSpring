package edu.course.minispring.exception;

/**
 * 容器关闭阶段有 @Destroy 方法执行失败时抛出（任务书 4.3）。
 *
 * <p>语义是“清理已尽力完成，但存在失败”：容器会继续销毁其余单例，
 * 全部处理完后才抛出本异常汇总失败项，避免一个清理方法的异常导致其余资源泄漏。</p>
 */
public class BeanDestructionException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public BeanDestructionException(String message, Throwable cause) {
        super(message, cause);
    }
}
