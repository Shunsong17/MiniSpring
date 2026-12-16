package edu.whu.minispring.beans;

import java.util.Objects;
import java.util.function.Supplier;

/** Counts only calls through this decorator. Single-threaded by assignment scope. */
public final class MetricsBeanFactory implements BeanFactory {
    private final BeanFactory delegate;
    private long total;
    private long successful;
    private long failed;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public Object getBean(String name) {
        return count(() -> delegate.getBean(name));
    }

    @Override
    public <T> T getBean(Class<T> type) {
        return count(() -> delegate.getBean(type));
    }

    private <T> T count(Supplier<T> retrieval) {
        total++;
        boolean success = false;
        try {
            T bean = retrieval.get();
            success = true;
            return bean;
        } finally {
            if (success) {
                successful++;
            } else {
                failed++;
            }
        }
    }

    public BeanAccessStats getBeanAccessStats() {
        return new BeanAccessStats(total, successful, failed);
    }
}
