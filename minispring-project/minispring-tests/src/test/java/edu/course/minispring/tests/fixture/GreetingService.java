package edu.course.minispring.tests.fixture;

/**
 * {@link Greeting} 的简单实现，注册在业务接口名下（T01）。
 */
public class GreetingService implements Greeting {

    public GreetingService() {
    }

    @Override
    public String greet(String name) {
        return "hello, " + name;
    }
}
