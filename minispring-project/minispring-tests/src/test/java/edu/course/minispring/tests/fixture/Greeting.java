package edu.course.minispring.tests.fixture;

/**
 * 最小业务接口替身：用于验证“按名称”和“按业务接口类型”两种获取方式（T01）。
 */
public interface Greeting {

    String greet(String name);
}
