package edu.course.minispring.exception;

/**
 * 注册 Bean 定义失败时抛出：名称为空、类为 null、名称重复。
 *
 * <p>任务书 4.1 要求“重复注册立即抛出清晰异常，不得覆盖”——覆盖会让后注册的定义
 * 静默替换先注册的定义，是容器最难排查的一类故障。</p>
 */
public class BeanRegistrationException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public BeanRegistrationException(String message) {
        super(message);
    }
}
