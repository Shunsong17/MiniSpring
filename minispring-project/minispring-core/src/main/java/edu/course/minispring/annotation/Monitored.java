package edu.course.minispring.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要增强的 public 业务实现方法（任务书 4.4）。
 *
 * <p>语义由 AOP 层负责（成员 B 的 B-01/B-02/B-03）：标在实现类的 public 方法上，
 * 框架通过接口方法反查实现方法决定是否增强；未标注的方法不进入拦截器。
 * 本注解在 core 中先定义并保持 RUNTIME 保留，供增强器读取。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Monitored {
}
