package edu.course.minispring.beans;

import edu.course.minispring.ScopeType;
import edu.course.minispring.exception.BeanRegistrationException;
import edu.course.minispring.exception.NoSuchBeanException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 基于有序映射的默认注册表实现。
 *
 * <p>选择 {@link LinkedHashMap} 是为了让“按类型命中多个候选”时的候选顺序等于注册顺序，
 * 错误信息可复现——但命中多个仍然是歧义，不会静默采用第一个。</p>
 */
public final class DefaultBeanDefinitionRegistry implements BeanDefinitionRegistry {

    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();

    @Override
    public void register(BeanDefinition definition) {
        String name = definition.name();
        BeanDefinition existing = definitions.get(name);
        if (existing != null) {
            throw new BeanRegistrationException("Bean 名称 '" + name + "' 已被注册为 "
                    + existing.describe() + "，不允许重复注册或覆盖。请改用不同的名称，"
                    + "或确认是否重复调用了 register(...)。");
        }
        definitions.put(name, definition);
    }

    @Override
    public boolean contains(String name) {
        return name != null && definitions.containsKey(name);
    }

    @Override
    public Optional<BeanDefinition> find(String name) {
        return Optional.ofNullable(definitions.get(name));
    }

    @Override
    public BeanDefinition getRequired(String name) {
        BeanDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new NoSuchBeanException("未找到名为 '" + name + "' 的 Bean。当前已注册："
                    + names() + "。依赖必须在容器中显式注册，框架不会因为类被引用就自动发现它。");
        }
        return definition;
    }

    @Override
    public List<BeanDefinition> definitions() {
        return List.copyOf(definitions.values());
    }

    @Override
    public List<BeanDefinition> findAssignableTo(Class<?> requiredType) {
        if (requiredType == null) {
            throw new IllegalArgumentException("按类型查找时 requiredType 不能为 null");
        }
        List<BeanDefinition> matched = new ArrayList<>();
        for (BeanDefinition definition : definitions.values()) {
            if (requiredType.isAssignableFrom(definition.implementationClass())) {
                matched.add(definition);
            }
        }
        return Collections.unmodifiableList(matched);
    }

    @Override
    public int size() {
        return definitions.size();
    }

    private String names() {
        if (definitions.isEmpty()) {
            return "（空）";
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, BeanDefinition> entry : definitions.entrySet()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(entry.getKey());
        }
        return builder.toString();
    }

    /** 便于诊断：返回 “名称 -> 实现类(作用域)” 的多行描述。 */
    public String describeAll() {
        StringBuilder builder = new StringBuilder();
        for (BeanDefinition definition : definitions.values()) {
            builder.append("  ").append(definition.describe()).append(System.lineSeparator());
        }
        return builder.toString();
    }

    /** 统计某作用域下的定义数量，供诊断使用。 */
    public long countByScope(ScopeType scopeType) {
        return definitions.values().stream().filter(d -> d.scope() == scopeType).count();
    }
}
