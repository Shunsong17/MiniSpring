package edu.course.minispring.exception;

/**
 * @Qualifier 指定的名称存在，但其 Bean 类型与构造器参数类型不兼容时抛出（任务书 4.2）。
 *
 * <p>与“名称不存在”区分开，是为了让错误信息直接指出：问题不是漏注册，而是名字写串了。</p>
 */
public class DependencyTypeMismatchException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public DependencyTypeMismatchException(String message) {
        super(message);
    }
}
