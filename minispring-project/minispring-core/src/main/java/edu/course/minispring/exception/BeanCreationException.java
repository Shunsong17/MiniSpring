package edu.course.minispring.exception;

/**
 * 创建 Bean 实例失败时抛出：构造器内部抛异常、无法访问、类不可实例化等（任务书 4.2）。
 *
 * <p>本异常只负责“包装并补充上下文”（哪个 Bean、哪个构造器），不吞掉原始异常：
 * 业务构造器抛出的异常通过 {@link #getCause()} 原样保留。</p>
 */
public class BeanCreationException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public BeanCreationException(String message) {
        super(message);
    }

    public BeanCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}
