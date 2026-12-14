package edu.course.minispring.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记销毁回调：容器关闭时清理已成功初始化的单例目标对象（任务书 4.3）。
 *
 * <p>方法须为 public、无参、返回 void。销毁按初始化完成顺序的逆序执行；
 * prototype 实例不由容器销毁。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Destroy {
}
