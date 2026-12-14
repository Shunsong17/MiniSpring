package edu.course.minispring.exception;

/**
 * 构造器参数类型不在本框架支持范围内时抛出。
 *
 * <p>任务书 4.2 明确“不支持值类型与可选依赖参数”。本框架因此拒绝基本类型
 * （依赖必须是容器管理的对象）与 {@link java.util.Optional}（可选依赖会让“缺失”
 * 变成静默行为，与本作业“缺失必须报错”的语义冲突）。</p>
 */
public class UnsupportedDependencyTypeException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public UnsupportedDependencyTypeException(String message) {
        super(message);
    }
}
