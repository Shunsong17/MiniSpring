package edu.course.minispring.aop;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

/** Measures elapsed monotonic time on normal and exceptional completion. */
public final class TimerInterceptor implements MethodInterceptor {
    private final Consumer<String> trace;
    private final LongConsumer elapsedNanos;

    public TimerInterceptor(Consumer<String> trace, LongConsumer elapsedNanos) {
        this.trace = Objects.requireNonNull(trace);
        this.elapsedNanos = Objects.requireNonNull(elapsedNanos);
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        trace.accept("timer-start");
        long start = System.nanoTime();
        try {
            return invocation.proceed();
        } finally {
            long elapsed = System.nanoTime() - start;
            try {
                trace.accept("timer-end");
            } finally {
                elapsedNanos.accept(elapsed);
            }
        }
    }
}

