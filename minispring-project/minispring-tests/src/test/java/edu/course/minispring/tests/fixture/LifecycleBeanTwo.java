package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;

/**
 * 生命周期替身之二：与 {@link LifecycleBeanOne} 配合验证“按初始化完成顺序逆序销毁”。
 */
public class LifecycleBeanTwo {

    public LifecycleBeanTwo() {
    }

    @Init
    public void init() {
        EventLog.record("init-two");
    }

    @Destroy
    public void destroy() {
        EventLog.record("destroy-two");
    }
}
