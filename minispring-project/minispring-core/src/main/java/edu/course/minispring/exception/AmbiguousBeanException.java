package edu.course.minispring.exception;

/**
 * 按类型查找命中多个候选、且没有 @Qualifier 精确选择时抛出（任务书 4.1、4.2）。
 *
 * <p>“多候选”必须报歧义而不是随便挑一个：随便挑会让装配结果依赖注册顺序，
 * 属于隐式行为，正是本作业要求避免的。</p>
 */
public class AmbiguousBeanException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public AmbiguousBeanException(String message) {
        super(message);
    }
}
