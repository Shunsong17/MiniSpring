package edu.course.minispring.factory;

import edu.course.minispring.ScopeType;
import edu.course.minispring.annotation.Qualifier;
import edu.course.minispring.beans.BeanDefinition;
import edu.course.minispring.beans.BeanDefinitionRegistry;
import edu.course.minispring.exception.AmbiguousBeanException;
import edu.course.minispring.exception.BeanCreationException;
import edu.course.minispring.exception.BeanTypeMismatchException;
import edu.course.minispring.exception.CircularDependencyException;
import edu.course.minispring.exception.DependencyTypeMismatchException;
import edu.course.minispring.exception.NoSuitableConstructorException;
import edu.course.minispring.exception.NoSuchBeanException;
import edu.course.minispring.exception.UnsupportedDependencyTypeException;
import edu.course.minispring.lifecycle.LifecycleManager;
import edu.course.minispring.scope.PrototypeScope;
import edu.course.minispring.scope.Scope;
import edu.course.minispring.scope.SingletonScope;
import edu.course.minispring.spi.BeanDescriptor;
import edu.course.minispring.spi.BeanEnhancer;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 默认 BeanFactory：负责“按需创建 + 依赖装配 + 作用域选择 + 生命周期回调 + 增强”。
 *
 * <p>它<strong>不</strong>做三件事：不注册定义（那是注册表的责任）、不统计访问（那是装饰器的责任）、
 * 不生成代理（那是 {@link BeanEnhancer} 的责任）。职责单一，才能被装饰、被替换、被单独测试。</p>
 *
 * <p>内部解析依赖时直接调用自身的 {@code getBean}，不经过任何装饰器：
 * 这正是任务书 4.5“内部递归依赖解析不计数”的实现方式——计数只发生在对外入口。</p>
 */
public final class DefaultBeanFactory implements BeanFactory {

    private final BeanDefinitionRegistry registry;
    private final BeanEnhancer enhancer;
    private final LifecycleManager lifecycle;

    private final Scope singletonScope = new SingletonScope();
    private final Scope prototypeScope = new PrototypeScope();

    /** 当前创建路径，用于循环依赖检测；创建结束（无论成败）必须复位。 */
    private final LinkedHashSet<String> creationPath = new LinkedHashSet<>();

    public DefaultBeanFactory(BeanDefinitionRegistry registry, BeanEnhancer enhancer, LifecycleManager lifecycle) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.enhancer = Objects.requireNonNull(enhancer, "enhancer");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
    }

    @Override
    public Object getBean(String name) {
        return obtain(registry.getRequired(name));
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        Objects.requireNonNull(requiredType, "requiredType");
        List<BeanDefinition> candidates = registry.findAssignableTo(requiredType);
        if (candidates.isEmpty()) {
            throw new NoSuchBeanException("按类型 " + requiredType.getName()
                    + " 未找到已注册的 Bean。按类型查找使用“注册实现类可赋值”规则，"
                    + "因此接口需要由某个已注册的实现类来满足。当前已注册：" + registeredNames());
        }
        if (candidates.size() > 1) {
            throw new AmbiguousBeanException("按类型 " + requiredType.getName() + " 命中 "
                    + candidates.size() + " 个候选：" + names(candidates)
                    + "。请改用按名称获取，或在依赖处用 @Qualifier(\"名称\") 精确指定。");
        }
        BeanDefinition definition = candidates.get(0);
        Object exposed = obtain(definition);
        if (!requiredType.isInstance(exposed)) {
            throw new BeanTypeMismatchException("Bean '" + definition.name() + "' 对外对象是 "
                    + exposed.getClass().getName() + "，不是请求的类型 " + requiredType.getName()
                    + "。若该 Bean 被 AOP 增强，请按其业务接口类型请求，"
                    + "而不是实现类（JDK 动态代理只实现接口）。");
        }
        return requiredType.cast(exposed);
    }

    /**
     * 关闭容器时调用：倒序销毁全部单例目标对象，并释放单例缓存。
     *
     * <p>即使某个 @Destroy 失败，也会先清空缓存再向调用方报告，避免容器留下“已关闭但仍持有引用”的假象。</p>
     */
    public void destroySingletons() {
        try {
            lifecycle.destroyAll();
        } finally {
            singletonScope.clear();
        }
    }

    // ------------------------------------------------------------------
    // 获取与创建
    // ------------------------------------------------------------------

    private Object obtain(BeanDefinition definition) {
        Scope scope = scopeOf(definition.scope());
        return scope.get(definition.name(), () -> create(definition));
    }

    private Scope scopeOf(ScopeType scopeType) {
        return switch (scopeType) {
            case SINGLETON -> singletonScope;
            case PROTOTYPE -> prototypeScope;
        };
    }

    /**
     * 创建并装配一个对象，返回其对外对象。
     *
     * <p>顺序固定为：检测循环 → 反射实例化（含递归解析构造器参数）→ @Init → 增强 → 交给作用域缓存。
     * finally 中复位创建标记，保证失败后容器仍可继续创建其他对象（任务书 4.2、T07）。</p>
     */
    private Object create(BeanDefinition definition) {
        String name = definition.name();
        if (creationPath.contains(name)) {
            throw new CircularDependencyException(circularPath(name));
        }
        creationPath.add(name);
        try {
            Object target = instantiate(definition);
            LifecycleManager.invokeInit(target);
            if (definition.scope() == ScopeType.SINGLETON) {
                // 初始化已成功，目标对象即纳入销毁计划：即使随后增强失败，也能在关闭时清理资源
                lifecycle.recordInitialized(target);
            }
            BeanDescriptor descriptor = new BeanDescriptor(name, definition.implementationClass(), definition.scope());
            Object exposed = enhancer.enhance(descriptor, target);
            if (exposed == null) {
                throw new BeanCreationException("Bean '" + name + "' 的增强器返回了 null；不增强时应返回目标对象本身");
            }
            return exposed;
        } finally {
            creationPath.remove(name);
        }
    }

    private Object instantiate(BeanDefinition definition) {
        Class<?> implementationClass = definition.implementationClass();
        if (implementationClass.isInterface() || Modifier.isAbstract(implementationClass.getModifiers())) {
            throw new BeanCreationException("Bean '" + definition.name() + "' 注册的 "
                    + implementationClass.getName() + " 不是可实例化的具体类");
        }
        Constructor<?>[] constructors = implementationClass.getConstructors();
        if (constructors.length != 1) {
            throw new NoSuitableConstructorException("Bean '" + definition.name() + "' 的实现类 "
                    + implementationClass.getName() + " 必须恰好有一个 public 构造器，实际有 "
                    + constructors.length + " 个。本框架只支持“唯一 public 构造器 + 构造器参数注入”。");
        }
        Constructor<?> constructor = constructors[0];
        Object[] arguments = resolveArguments(definition, constructor);
        try {
            return constructor.newInstance(arguments);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new BeanCreationException("创建 Bean '" + definition.name() + "' 时构造器抛出异常："
                    + cause.getClass().getName() + ": " + cause.getMessage(), cause);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new BeanCreationException("无法通过构造器创建 Bean '" + definition.name() + "'（"
                    + implementationClass.getName() + "）", e);
        }
    }

    private Object[] resolveArguments(BeanDefinition owner, Constructor<?> constructor) {
        Parameter[] parameters = constructor.getParameters();
        Object[] arguments = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            arguments[i] = resolveArgument(owner, i, parameters[i]);
        }
        return arguments;
    }

    private Object resolveArgument(BeanDefinition owner, int index, Parameter parameter) {
        Class<?> parameterType = parameter.getType();
        String position = "Bean '" + owner.name() + "' 的构造器第 " + (index + 1) + " 个参数（"
                + parameterType.getSimpleName() + "）";

        if (parameterType.isPrimitive()) {
            throw new UnsupportedDependencyTypeException(position + " 是基本类型。本框架只注入已注册 Bean 的引用，"
                    + "不支持值类型参数，请把配置值封装为对象后注册。");
        }
        if (Optional.class.equals(parameterType)) {
            throw new UnsupportedDependencyTypeException(position + " 是 Optional。本框架不支持可选依赖："
                    + "缺失的依赖必须显式失败，而不是变成 null 或空值。");
        }

        Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
        if (qualifier != null) {
            return resolveQualified(owner, parameterType, qualifier, position);
        }

        List<BeanDefinition> candidates = registry.findAssignableTo(parameterType);
        if (candidates.isEmpty()) {
            throw new NoSuchBeanException(position + " 无法注入：没有任何已注册 Bean 的实现类可赋值给 "
                    + parameterType.getName() + "。依赖必须在容器中显式注册，框架不会因为某个类出现在"
                    + "构造器参数里就自动发现并创建它。当前已注册：" + registeredNames());
        }
        if (candidates.size() > 1) {
            throw new AmbiguousBeanException(position + " 命中 " + candidates.size() + " 个候选："
                    + names(candidates) + "。请用 @Qualifier(\"名称\") 精确指定要注入哪一个。");
        }
        return obtainDependency(parameterType, candidates.get(0), position);
    }

    private Object resolveQualified(BeanDefinition owner, Class<?> parameterType, Qualifier qualifier, String position) {
        BeanDefinition target = registry.getRequired(qualifier.value());
        if (!parameterType.isAssignableFrom(target.implementationClass())) {
            throw new DependencyTypeMismatchException(position + " 用 @Qualifier(\"" + qualifier.value()
                    + "\") 指向 Bean '" + target.name() + "'，但其实现类 " + target.implementationClass().getName()
                    + " 与参数类型 " + parameterType.getName() + " 不兼容。这通常说明名称写错了，"
                    + "而不是忘记了注册。");
        }
        return obtainDependency(parameterType, target, position);
    }

    private Object obtainDependency(Class<?> parameterType, BeanDefinition target, String position) {
        // 走自身的 getBean，不经过装饰器：内部依赖解析不计入对外访问统计（任务书 4.5）
        Object dependency = getBean(target.name());
        if (!parameterType.isInstance(dependency)) {
            throw new DependencyTypeMismatchException(position + " 期望 " + parameterType.getName()
                    + "，实际得到 " + dependency.getClass().getName()
                    + "。若目标 Bean 被 AOP 增强，参数应声明其业务接口类型而不是实现类。");
        }
        return dependency;
    }

    // ------------------------------------------------------------------
    // 诊断辅助
    // ------------------------------------------------------------------

    private String circularPath(String repeatedName) {
        StringBuilder builder = new StringBuilder();
        for (String step : creationPath) {
            builder.append(step).append(" -> ");
        }
        builder.append(repeatedName);
        return builder.toString();
    }

    private String registeredNames() {
        List<BeanDefinition> all = registry.definitions();
        if (all.isEmpty()) {
            return "（空）";
        }
        return names(all);
    }

    private String names(List<BeanDefinition> definitions) {
        StringBuilder builder = new StringBuilder();
        for (BeanDefinition definition : definitions) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(definition.name());
        }
        return builder.toString();
    }
}
