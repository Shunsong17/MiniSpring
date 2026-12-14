package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Qualifier;

/**
 * @Qualifier 指向一个存在但类型不兼容的 Bean：应报“类型不兼容”而不是“缺失”（T06）。
 */
public class WrongQualifierConsumer {

    private final Notifier notifier;

    public WrongQualifierConsumer(@Qualifier("greeting") Notifier notifier) {
        this.notifier = notifier;
    }

    public Notifier notifier() {
        return notifier;
    }
}
