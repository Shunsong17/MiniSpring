package edu.course.minispring.tests.fixture;

/**
 * 通知渠道接口：用两个实现制造“同类型多候选”的歧义场景（T05、T06）。
 */
public interface Notifier {

    String channel();
}
