package edu.course.minispring.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 在构造器参数上按“已注册 Bean 的精确名称”限定依赖（任务书第三章注解表）。
 *
 * <p>只在参数类型存在多个候选时需要；名称不存在或类型不兼容都必须明确报错。
 * 注意：它只做“在已注册定义中挑选”，不负责发现类。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Qualifier {

    /** 目标 Bean 的注册名称，精确匹配。 */
    String value();
}
