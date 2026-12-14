package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Qualifier;

/**
 * 用 @Qualifier 精确指定候选（T06）。
 */
public class QualifiedConsumer {

    private final Notifier notifier;

    public QualifiedConsumer(@Qualifier("smsNotifier") Notifier notifier) {
        this.notifier = notifier;
    }

    public Notifier notifier() {
        return notifier;
    }
}
