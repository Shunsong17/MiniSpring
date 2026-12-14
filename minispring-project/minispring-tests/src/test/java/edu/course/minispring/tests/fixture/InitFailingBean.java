package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

/**
 * 初始化失败的替身：验证“只有成功初始化的对象才进入销毁计划”（任务书 4.3）。
 */
public class InitFailingBean {

    public InitFailingBean() {
    }

    @Init
    public void init() {
        EventLog.record("init-broken");
        throw new IllegalStateException("模拟初始化失败");
    }

    @Destroy
    public void destroy() {
        EventLog.record("destroy-broken");
    }
}
