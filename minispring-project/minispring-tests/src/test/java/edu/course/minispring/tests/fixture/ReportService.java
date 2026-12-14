package edu.course.minispring.tests.fixture;

/**
 * 依赖 {@link Repository} 的协作对象：验证构造器注入与 singleton 依赖复用（T04）。
 */
public class ReportService {

    private final Repository repository;

    public ReportService(Repository repository) {
        this.repository = repository;
    }

    public Repository repository() {
        return repository;
    }

    public String describe() {
        return "report over " + repository.name();
    }
}
