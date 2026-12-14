package edu.course.minispring.exception;

/**
 * 按名称或类型找不到 Bean 时抛出。
 *
 * <p>任务书 4.1、4.2 要求“零候选报缺失”，“不得给缺失依赖注入 null”。因此缺失依赖
 * 与缺失 getBean 都走本异常，并在消息中给出查找依据与可能的修正方式。</p>
 */
public class NoSuchBeanException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public NoSuchBeanException(String message) {
        super(message);
    }
}
