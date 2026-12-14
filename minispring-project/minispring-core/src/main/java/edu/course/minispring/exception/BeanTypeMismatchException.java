package edu.course.minispring.exception;

/**
 * 获取到的对外对象与请求的类型不匹配时抛出。
 *
 * <p>典型场景：Bean 被 AOP 增强后对外是接口代理，此时按具体实现类请求必须给出
 * 清晰的类型错误，而不是 ClassCastException（任务书 4.4）。本异常也用于按类型
 * 查找命中定义、但对外对象并非该类型的场景。</p>
 */
public class BeanTypeMismatchException extends MiniSpringException {

    private static final long serialVersionUID = 1L;

    public BeanTypeMismatchException(String message) {
        super(message);
    }
}
