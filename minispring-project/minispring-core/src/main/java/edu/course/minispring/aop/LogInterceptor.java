package edu.course.minispring.aop;

import java.util.Objects;
import java.util.function.Consumer;

/** Outermost interceptor. The trace callback must not throw. */
public final class LogInterceptor implements MethodInterceptor {
    private final Consumer<String> trace;
    public LogInterceptor(Consumer<String> trace) { this.trace = Objects.requireNonNull(trace); }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        trace.accept("log-enter");
        try {
            return invocation.proceed();
        } finally {
            trace.accept("log-exit");
        }
    }
}

