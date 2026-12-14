package edu.course.minispring.tests.fixture;

/**
 * 直接依赖 {@link Notifier} 但未加 @Qualifier：两个候选时应报歧义（T05）。
 */
public class AmbiguousConsumer {

    private final Notifier notifier;

    public AmbiguousConsumer(Notifier notifier) {
        this.notifier = notifier;
    }

    public Notifier notifier() {
        return notifier;
    }
}
