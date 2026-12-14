package edu.course.minispring.beans;

import java.util.List;
import java.util.Optional;

/**
 * Bean 定义的注册表：只负责“保存 / 查询元数据”，不创建对象。
 *
 * <p>它的存在是为了让“定义来源”可以扩展：必做的 {@code register(...)} 是直接来源，
 * 选做的 @Component 扫描器将来也应把定义交给同一个注册表，而不是另起一套创建机制
 * （任务书 3.2）。</p>
 */
public interface BeanDefinitionRegistry {

    /**
     * 保存一条定义。
     *
     * @throws edu.course.minispring.exception.BeanRegistrationException 名称重复
     */
    void register(BeanDefinition definition);

    boolean contains(String name);

    Optional<BeanDefinition> find(String name);

    /**
     * 按名称取定义，不存在时抛出带修正提示的缺失异常。
     */
    BeanDefinition getRequired(String name);

    /** 按注册顺序返回全部定义（用于诊断、日志与统计快照）。 */
    List<BeanDefinition> definitions();

    /**
     * 返回“实现类可赋值给 requiredType”的全部定义，保持注册顺序。
     *
     * <p>类型匹配以注册的实现类为准，而不是以某个已创建实例为准，
     * 这样即使对象尚未创建也能完成查找与歧义判断。</p>
     */
    List<BeanDefinition> findAssignableTo(Class<?> requiredType);

    int size();
}
