package edu.course.minispring.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记初始化回调：实例化与依赖注入完成后执行（任务书 4.3）。
 *
 * <p>方法须为 public、无参、返回 void。每个实际目标对象最多执行一次；
 * prototype 每次创建都会执行一次。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Init {
}
