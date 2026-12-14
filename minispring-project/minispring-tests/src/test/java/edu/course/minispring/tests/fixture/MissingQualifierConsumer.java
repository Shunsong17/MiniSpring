package edu.course.minispring.tests.fixture;

import edu.course.minispring.annotation.Qualifier;

/**
 * @Qualifier 指向一个从未注册的名称：应报“缺失”，并给出当前已注册列表（T06）。
 */
public class MissingQualifierConsumer {

    private final Notifier notifier;

    public MissingQualifierConsumer(@Qualifier("missingNotifier") Notifier notifier) {
        this.notifier = notifier;
    }

    public Notifier notifier() {
        return notifier;
    }
}
