package edu.course.minispring.exception;

/**
 * 容器状态不允许当前操作时抛出。
 *
 * <p>典型场景：start() 之后再次 register()、未 start() 就 getBean()、close() 之后继续 getBean()。
 * 任务书 4.1 要求这些情况“明确拒绝”，而不是静默返回 null。</p>
 */
public class ContainerStateException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public ContainerStateException(String message) {
        super(message);
    }
}
