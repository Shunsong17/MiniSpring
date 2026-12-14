package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

/**
 * 生命周期替身之一：把 init / destroy 写入 {@link EventLog}，用于断言逆序销毁（T08）。
 */
public class LifecycleBeanOne {

    public LifecycleBeanOne() {
    }

    @Init
    public void init() {
        EventLog.record("init-one");
    }

    @Destroy
    public void destroy() {
        EventLog.record("destroy-one");
    }
}
