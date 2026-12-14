package edu.course.minispring.exception;

/**
 * 注册的类不满足“具体类且恰好一个 public 构造器”时抛出（任务书 4.2）。
 */
public class NoSuitableConstructorException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public NoSuitableConstructorException(String message) {
        super(message);
    }
}
