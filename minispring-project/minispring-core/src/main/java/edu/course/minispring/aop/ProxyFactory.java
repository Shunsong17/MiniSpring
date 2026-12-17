package edu.course.minispring.aop;

import edu.course.minispring.annotation.Monitored;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/** JDK interface proxies with implementation-method annotation matching. */
public final class ProxyFactory {
    private static final System.Logger LOGGER = System.getLogger(ProxyFactory.class.getName());
    private final Consumer<String> trace;

    public ProxyFactory() {
        this(event -> LOGGER.log(System.Logger.Level.INFO, event));
    }

    /** Inject an append-only recorder for deterministic tests. It must not throw. */
    public ProxyFactory(Consumer<String> trace) {
        this.trace = Objects.requireNonNull(trace);
    }

    public Object createProxy(Object target) {
        Objects.requireNonNull(target);
        Class<?> implementation = target.getClass();
        boolean monitored = Arrays.stream(implementation.getMethods()).anyMatch(this::isMonitored);
        if (!monitored) {
            return target;
        }
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        for (Class<?> type = implementation; type != null; type = type.getSuperclass()) {
            interfaces.addAll(Arrays.asList(type.getInterfaces()));
        }
        if (interfaces.isEmpty()) {
            throw new IllegalArgumentException("@Monitored requires a business interface on " + implementation.getName());
        }
        List<MethodInterceptor> interceptors = List.of(
                new LogInterceptor(trace),
                new TimerInterceptor(trace, nanos -> LOGGER.log(System.Logger.Level.DEBUG, "elapsedNanos=" + nanos)));
        return Proxy.newProxyInstance(implementation.getClassLoader(), interfaces.toArray(Class<?>[]::new),
                (proxy, method, arguments) -> {
                    if (isObjectMethod(method)) {
                        return switch (method.getName()) {
                            case "equals" -> proxy == arguments[0];
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "toString" -> "MiniSpring proxy for " + implementation.getName();
                            default -> throw new IllegalStateException("Unexpected Object method " + method);
                        };
                    }
                    Method implementationMethod = implementation.getMethod(method.getName(), method.getParameterTypes());
                    // A new context is also used for plain methods to unwrap reflective exceptions consistently.
                    return new MethodInvocation(target, implementationMethod, arguments,
                            isMonitored(implementationMethod) ? interceptors : List.of()).proceed();
                });
    }

    /** Use for both typed public lookup and constructor parameter assignment. */
    public <T> T requireType(Object bean, Class<T> type) {
        Objects.requireNonNull(bean);
        Objects.requireNonNull(type);
        if (!type.isInstance(bean)) {
            String hint = Proxy.isProxyClass(bean.getClass()) ? "; request its business interface instead" : "";
            throw new IllegalArgumentException("Bean is not assignable to " + type.getName() + hint);
        }
        return type.cast(bean);
    }

    private boolean isMonitored(Method method) {
        return Modifier.isPublic(method.getModifiers()) && !Modifier.isStatic(method.getModifiers())
                && !isObjectMethod(method) && method.isAnnotationPresent(Monitored.class);
    }

    private static boolean isObjectMethod(Method method) {
        try {
            Object.class.getMethod(method.getName(), method.getParameterTypes());
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        }
    }
}

