package edu.course.minispring.aop;

import edu.course.minispring.exception.BeanCreationException;
import edu.course.minispring.spi.BeanDescriptor;
import edu.course.minispring.spi.BeanEnhancer;

import java.lang.reflect.Proxy;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 把成员 B 的 {@link ProxyFactory} 接到容器的 {@link BeanEnhancer} 接缝上。
 *
 * <p>容器只在对象创建并初始化之后调用 {@link #enhance}，它不知道代理、拦截器和
 * {@code @Monitored} 的细节；这个类负责把“是否增强、如何增强”翻译成 JDK 动态代理。
 * 因此 AOP 与容器创建流程保持独立，默认装配即可获得增强能力。</p>
 *
 * <p>若一个标注了 {@code @Monitored} 的类没有实现任何业务接口，JDK 代理无法创建；
 * 这里把代理层的 {@link IllegalArgumentException} 转成带 Bean 名称的
 * {@link BeanCreationException}，让启动/获取阶段得到可读的错误（任务书 4.4）。</p>
 */
public final class JdkProxyBeanEnhancer implements BeanEnhancer {

    private final ProxyFactory proxyFactory;

    /** 生产用法：拦截器轨迹写入 System.Logger。 */
    public JdkProxyBeanEnhancer() {
        this(new ProxyFactory());
    }

    /**
     * 测试用法：把拦截器轨迹交给调用方记录，便于断言固定顺序。
     */
    public JdkProxyBeanEnhancer(Consumer<String> trace) {
        this(new ProxyFactory(trace));
    }

    public JdkProxyBeanEnhancer(ProxyFactory proxyFactory) {
        this.proxyFactory = Objects.requireNonNull(proxyFactory, "proxyFactory");
    }

    @Override
    public Object enhance(BeanDescriptor descriptor, Object target) {
        try {
            return proxyFactory.createProxy(target);
        } catch (IllegalArgumentException e) {
            throw new BeanCreationException("Bean '" + descriptor.name() + "' 无法完成 @Monitored 增强："
                    + e.getMessage() + "。@Monitored 只能用于实现了业务接口的类；请让该 Bean 实现业务接口，"
                    + "或移除无需增强的方法上的 @Monitored。", e);
        }
    }

    @Override
    public boolean isEnhanced(Object exposedObject, BeanDescriptor descriptor) {
        return exposedObject != null && Proxy.isProxyClass(exposedObject.getClass());
    }
}
