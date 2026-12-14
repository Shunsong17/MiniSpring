package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

/**
 * 销毁失败的替身：验证“某个 @Destroy 抛异常后仍继续清理其他单例，并汇总报告”（任务书 4.3）。
 */
public class DestroyFailingBean {

    public DestroyFailingBean() {
    }

    @Init
    public void init() {
        EventLog.record("init-failing");
    }

    @Destroy
    public void destroy() {
        EventLog.record("destroy-failing");
        throw new IllegalStateException("模拟清理失败");
    }
}
