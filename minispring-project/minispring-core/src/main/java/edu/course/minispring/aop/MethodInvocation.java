package edu.course.minispring.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/** One call, one cursor. Never reuse an instance across proxy invocations. */
public final class MethodInvocation {
    private final Object target;
    private final Method method;
    private final Object[] arguments;
    private final List<MethodInterceptor> interceptors;
    private int index;
    private boolean targetInvoked;

    public MethodInvocation(Object target, Method method, Object[] arguments,
                            List<MethodInterceptor> interceptors) {
        this.target = Objects.requireNonNull(target);
        this.method = Objects.requireNonNull(method);
        this.arguments = arguments == null ? new Object[0] : arguments.clone();
        this.interceptors = List.copyOf(interceptors);
    }

    public Object proceed() throws Throwable {
        if (targetInvoked) {
            throw new IllegalStateException("Target has already been invoked for " + method);
        }
        if (index < interceptors.size()) {
            return interceptors.get(index++).invoke(this);
        }
        // Set before invocation so a throwing target cannot be retried either.
        targetInvoked = true;
        try {
            if (!method.canAccess(target) && !method.trySetAccessible()) {
                throw new IllegalAccessException("Cannot access implementation method " + method);
            }
            return method.invoke(target, arguments);
        } catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }
}

