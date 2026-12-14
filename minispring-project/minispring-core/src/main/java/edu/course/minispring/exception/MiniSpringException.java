package edu.course.minispring.exception;

/**
 * MiniSpring 所有可预期错误的基类。
 *
 * <p>框架统一使用非受检异常：容器使用错误（状态不对、依赖缺失、定义冲突）属于调用方的
 * 编程错误，不应强迫业务代码层层声明 throws。</p>
 */
public class MiniSpringException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MiniSpringException(String message) {
        super(message);
    }

    public MiniSpringException(String message, Throwable cause) {
        super(message, cause);
    }
}
