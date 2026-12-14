package edu.course.minispring.tests.fixture;

/**
 * {@link Repository} 的内存实现（T04）。
 */
public class InMemoryRepository implements Repository {

    public InMemoryRepository() {
    }

    @Override
    public String name() {
        return "in-memory";
    }
}
