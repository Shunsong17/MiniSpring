# A B C 正式接口与集成契约

本文描述小组 main 提交 f54470f 的当前接口，替代 B 独立阶段的接入提案。正式 Maven 根目录为 `minispring-project/`。内核统一为 `edu.course.minispring`，C 业务包保留 `edu.whu.minispring.demo.*`。

## 公开接口

MiniApplicationContext 实现 AutoCloseable，签名摘要如下。完整声明和校验以源码为准。

```java
void register(String name, Class<?> implementationClass, ScopeType scope);
void register(String name, Class<?> implementationClass);
void start();
Object getBean(String name);
<T> T getBean(Class<T> requiredType);
BeanAccessStats getBeanAccessStats();
void close();
```

ScopeType 提供 SINGLETON 与 PROTOTYPE。注册仅在 NEW，启动建立装配链，第一次获取才创建对象。按类型以注册实现类筛选唯一候选，再检查最终对象能否赋值。只在 RUNNING 时获取成功，关闭幂等。

```java
// edu.course.minispring.factory
public interface BeanFactory {
    Object getBean(String name);
    <T> T getBean(Class<T> requiredType);
}

// edu.course.minispring.metrics
public record BeanAccessStats(long totalRequests,
                              long successfulRequests,
                              long failedRequests) {}
```

实际 BeanAccessStats 校验非负和 total = successful + failed，并提供 empty()、describe()。MetricsBeanFactory 实现 BeanFactory、BeanAccessMetrics，构造参数为真实委托，snapshot() 和 getBeanAccessStats() 返回不可变快照。

## AOP 接口

下面的类型位于 `edu.course.minispring.aop`，按所属类型展示方法摘要。

```java
// ProxyFactory
new ProxyFactory();
new ProxyFactory(Consumer<String> trace);
Object createProxy(Object target);
<T> T requireType(Object exposedBean, Class<T> requestedType);

// MethodInvocation
new MethodInvocation(Object target, Method implementationMethod,
                     Object[] arguments, List<MethodInterceptor> interceptors);
Object proceed() throws Throwable;

public interface MethodInterceptor {
    Object invoke(MethodInvocation invocation) throws Throwable;
}

new LogInterceptor(Consumer<String> trace);
new TimerInterceptor(Consumer<String> trace, LongConsumer elapsedNanos);
new JdkProxyBeanEnhancer();
new JdkProxyBeanEnhancer(Consumer<String> trace);
new JdkProxyBeanEnhancer(ProxyFactory proxyFactory);
```

ProxyFactory 固定安装日志和计时，日志在外层。MethodInvocation 可传入额外拦截器列表验证扩展，当前 ProxyFactory 没有公开动态追加链配置。JdkProxyBeanEnhancer 实现 A 的 spi.BeanEnhancer，把对象创建流程接入代理。

| 注解 | 元数据 | 语义 |
|---|---|---|
| annotation.Monitored | RUNTIME、METHOD | 匹配实现类 public 实例方法，接口单独标注不增强 |
| annotation.Qualifier | RUNTIME、PARAMETER | 构造器参数按指定名称选依赖并检查类型 |
| annotation.Init | RUNTIME、METHOD | public 无参 void 初始化方法 |
| annotation.Destroy | RUNTIME、METHOD | public 无参 void 单例目标清理方法 |

## 默认装配与八条约定

new MiniApplicationContext() 默认启用 JdkProxyBeanEnhancer 和 MetricsBeanFactory::new。完整构造器可传入 NoopBeanEnhancer.INSTANCE、BeanFactoryDecorator.identity() 显式关闭能力。无统计装饰器时返回零快照。

| 接入约定 | 当前落点 |
|---|---|
| 工厂保留定义查找、创建和解析 | DefaultBeanFactory 实现 BeanFactory，B 只组合包装 |
| 初始化后增强，区分目标与对外对象 | BeanEnhancer、SingletonScope、LifecycleManager 协作 |
| 内部依赖不回调外层 Context | DefaultBeanFactory 递归到自身 |
| 两个公开 getBean 各委托一次 | Context 直接调用装饰后的相应重载 |
| 代理赋值必须满足请求接口 | 工厂抛 BeanTypeMismatchException 并提示接口，手动使用可调用 requireType |
| 失败不缓存最终对象，关闭销毁目标 | 创建路径 finally 复位，生命周期保存目标；初始化后增强失败仍清理目标 |
| 运行后失败经过统计 | StateCheckedBeanFactory 位于 MetricsBeanFactory 内部，关闭后失败也计数 |
| 非获取动作不计数 | register/start/close/读快照和业务调用不改变获取统计 |

启动前链尚未建立，Context 直接拒绝获取，不计数。启动后缺失、歧义、类型错误和关闭后失败均计数。统计口径是公开获取请求，与业务执行次数、内部创建对象数分开。

## C 的正式装配

- 场地注册存储器、校园通知、名称为 emailNotice 的邮件通知和服务，通过 VenueOperations 获取，构造器参数以 Qualifier 选择邮件。
- 图书注册目录、记录存储器、策略、路由、工作流、服务、发布器与监听器，监听器在装配入口显式订阅。
- 邮件版选择 EmailNoticeSender，短信版选择 LegacySmsClient 和 SmsNoticeAdapter，注入 NoticeListener，工作流和监听器主体保持不变。
- Book、BorrowRequest、BorrowRecord 为领域数据，可以直接 new。

VenueContainerIntegrationTest 和 LibraryContainerIntegrationTest 使用真实 Context。BusinessAopCompatibilityTest 保留为手动装配兼容测试，两类证据分别统计。当前测试范围见 [测试矩阵](TEST-MATRIX.md)。
