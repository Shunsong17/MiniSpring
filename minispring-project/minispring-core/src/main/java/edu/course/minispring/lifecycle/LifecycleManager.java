package edu.course.minispring.lifecycle;

import edu.course.minispring.annotation.Destroy;
import edu.course.minispring.annotation.Init;
import edu.course.minispring.exception.BeanDestructionException;
import edu.course.minispring.exception.InvalidLifecycleMethodException;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 生命周期管理：执行 @Init / @Destroy，并按“初始化完成顺序的逆序”销毁单例目标对象。
 *
 * <p>三条关键约束（任务书 4.3）：</p>
 * <ol>
 *   <li>每个实际目标对象最多执行一次 @Init；prototype 每次创建执行一次。</li>
 *   <li>每个成功初始化的 singleton 目标对象最多执行一次 @Destroy；prototype 不由容器销毁。</li>
 *   <li>某个 @Destroy 抛异常后，仍继续清理其余单例，最后汇总报告。</li>
 * </ol>
 *
 * <p>记录的是<strong>目标对象</strong>而不是对外代理：代理上的方法调用会触发拦截器，
 * 而销毁回调属于对象自身状态清理，必须落在真实实例上。</p>
 */
public final class LifecycleManager {

    private static final Logger LOGGER = Logger.getLogger(LifecycleManager.class.getName());

    /** 初始化方法缓存：Class -> 已校验的方法列表，避免每次创建都做反射扫描。 */
    private static final Map<Class<?>, List<Method>> INIT_CACHE = new HashMap<>();
    private static final Map<Class<?>, List<Method>> DESTROY_CACHE = new HashMap<>();

    /** 成功完成初始化的单例目标对象，按完成顺序记录。 */
    private final List<Object> initializedSingletons = new ArrayList<>();

    /** 实例创建完成并初始化成功后调用；仅对 singleton 调用。 */
    public void recordInitialized(Object target) {
        initializedSingletons.add(target);
    }

    /** 当前已记录的单例目标数量。 */
    public int initializedCount() {
        return initializedSingletons.size();
    }

    /**
     * 倒序销毁全部单例目标对象，并清空记录。
     *
     * <p>重复调用不会重复销毁：第一次调用后记录即被清空（任务书 4.1：close 幂等）。</p>
     *
     * @throws BeanDestructionException 存在失败的 @Destroy 时，在清理完全部对象后抛出
     */
    public void destroyAll() {
        if (initializedSingletons.isEmpty()) {
            return;
        }
        List<Object> targets = new ArrayList<>(initializedSingletons);
        Collections.reverse(targets);
        initializedSingletons.clear();

        List<String> failures = new ArrayList<>();
        Throwable firstFailure = null;
        for (Object target : targets) {
            for (Method method : destroyMethodsOf(target.getClass())) {
                try {
                    method.invoke(target);
                } catch (InvocationTargetException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    failures.add(target.getClass().getSimpleName() + "#" + method.getName());
                    if (firstFailure == null) {
                        firstFailure = cause;
                    }
                    LOGGER.log(Level.SEVERE, "Bean 的 @Destroy 方法执行失败：" + describe(target, method)
                            + "，已继续清理其余单例", cause);
                } catch (ReflectiveOperationException e) {
                    failures.add(target.getClass().getSimpleName() + "#" + method.getName());
                    if (firstFailure == null) {
                        firstFailure = e;
                    }
                    LOGGER.log(Level.SEVERE, "@Destroy 方法无法调用：" + describe(target, method), e);
                }
            }
        }
        if (!failures.isEmpty()) {
            throw new BeanDestructionException("容器关闭时有 " + failures.size()
                    + " 个 @Destroy 方法执行失败：" + String.join(", ", failures)
                    + "；其余单例已按逆序清理完成。", firstFailure);
        }
    }

    /** 执行一个新建目标对象的 @Init 回调（public、无参、void）。 */
    public static void invokeInit(Object target) {
        for (Method method : initMethodsOf(target.getClass())) {
            try {
                method.invoke(target);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                throw new edu.course.minispring.exception.BeanCreationException(
                        "Bean '" + target.getClass().getName() + "' 的 @Init 方法 "
                                + method.getName() + " 抛出异常", cause);
            } catch (ReflectiveOperationException e) {
                throw new edu.course.minispring.exception.BeanCreationException(
                        "无法调用 Bean '" + target.getClass().getName() + "' 的 @Init 方法 "
                                + method.getName(), e);
            }
        }
    }

    /** 某个类上的 @Init 方法（已校验、按方法名排序保证可复现）。 */
    public static List<Method> initMethodsOf(Class<?> type) {
        return INIT_CACHE.computeIfAbsent(type, t -> collect(t, Init.class));
    }

    /** 某个类上的 @Destroy 方法。 */
    public static List<Method> destroyMethodsOf(Class<?> type) {
        return DESTROY_CACHE.computeIfAbsent(type, t -> collect(t, Destroy.class));
    }

    private static List<Method> collect(Class<?> type, Class<? extends Annotation> annotation) {
        List<Method> methods = new ArrayList<>();
        for (Method method : type.getMethods()) {
            if (!method.isAnnotationPresent(annotation)) {
                continue;
            }
            validate(type, method, annotation);
            methods.add(method);
        }
        methods.sort(Comparator.comparing(Method::getName).thenComparing(Method::getParameterCount));
        return List.copyOf(methods);
    }

    private static void validate(Class<?> type, Method method, Class<? extends Annotation> annotation) {
        String label = "@" + annotation.getSimpleName() + " 方法 " + type.getName() + "#" + method.getName();
        if (method.getParameterCount() != 0) {
            throw new InvalidLifecycleMethodException(label + " 必须无参，实际有 "
                    + method.getParameterCount() + " 个参数");
        }
        if (method.getReturnType() != void.class) {
            throw new InvalidLifecycleMethodException(label + " 必须返回 void，实际返回 "
                    + method.getReturnType().getName());
        }
        if (Modifier.isStatic(method.getModifiers())) {
            throw new InvalidLifecycleMethodException(label + " 不能是静态方法：生命周期回调必须在具体实例上执行");
        }
        if (!Modifier.isPublic(method.getModifiers())) {
            throw new InvalidLifecycleMethodException(label + " 必须是 public 方法");
        }
    }

    private static String describe(Object target, Method method) {
        return target.getClass().getName() + "#" + method.getName();
    }
}
