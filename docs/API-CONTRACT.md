# A B C 接口契约与接入说明

> **整合后状态（2026-12-18）**：本文件保留为 B 阶段的接口提出记录，其 8 条接入约定已被 A 的容器
> 按约定实现并接入 `minispring-project/`，默认上下文启用 AOP 与统计。逐条落点、包名变化与真实容器
> 测试结果见 [`整合说明与联调验收.md`](整合说明与联调验收.md)。下文“仍需组内对齐 / 未接入正式容器”
> 的表述属于阶段记录。

本文件随 B 阶段工程提出。包名沿用 C 的 `edu.whu.minispring`。已实现的 B 接口可直接编译使用，涉及 A 的容器接口仍需组内对齐，本文不代表 A 已签认。

## 本分支已实现的接口

```java
package edu.whu.minispring.beans;

public interface BeanFactory {
    Object getBean(String name);
    <T> T getBean(Class<T> type);
}

public record BeanAccessStats(
    long totalRequests,
    long successfulRequests,
    long failedRequests
) {}

// MetricsBeanFactory implements BeanFactory
new MetricsBeanFactory(BeanFactory delegate);
BeanAccessStats getBeanAccessStats();
```

```java
package edu.whu.minispring.aop;

// ProxyFactory
new ProxyFactory();
new ProxyFactory(Consumer<String> trace);
Object createProxy(Object target);
<T> T requireType(Object exposedBean, Class<T> requestedType);

// Each call owns one MethodInvocation
new MethodInvocation(Object target, Method implementationMethod,
                     Object[] arguments, List<MethodInterceptor> interceptors);
Object proceed() throws Throwable;

@FunctionalInterface
public interface MethodInterceptor {
    Object invoke(MethodInvocation invocation) throws Throwable;
}

new LogInterceptor(Consumer<String> trace);
new TimerInterceptor(Consumer<String> trace, LongConsumer elapsedNanos);
```

示例中的构造器与方法按所属类展示。完整声明见 core 源码。日志在外，计时在内。ProxyFactory 固定安装这两个拦截器。MethodInvocation 可以通过构造参数加入额外测试拦截器，用来验证责任链的推进机制。

| 注解包 `edu.whu.minispring.annotation` | 保留策略 | 目标 | 当前使用情况 |
|---|---|---|---|
| Monitored | RUNTIME | METHOD | 两业务的指定实现方法及代理测试 |
| Qualifier | RUNTIME | PARAMETER | VenueService 的通知参数，值为 emailNotice |
| Init | RUNTIME | METHOD | 注解定义，等待 A 的生命周期实现 |
| Destroy | RUNTIME | METHOD | 注解定义，等待 A 的生命周期实现 |

## 给 A 的容器接入约定

1. `DefaultBeanFactory implements BeanFactory` 保留注册定义查找、按类型候选解析、构造器注入、循环依赖、作用域和生命周期的实际逻辑。B 未新增同名空壳工厂。
2. 创建目标对象并完成依赖注入、初始化以后，调用一次 `proxyFactory.createProxy(rawTarget)`。singleton 分别保存原始目标和最终对外对象，后者缓存并用于后续获取及接口注入。
3. 构造器内部依赖解析直接进入未装饰的工厂或其内部解析方法。不得回调 Context 或 MetricsBeanFactory，否则会把内部查找误计为外部请求。
4. 对外 Context 的两个 getBean 入口各只调用一次 MetricsBeanFactory 对应重载。不得让按类型重载再调用 Context 的按名称重载。
5. 按实现类请求代理和构造器参数赋值，使用 `requireType(exposedBean, requestedType)`。按类型候选选择仍基于 BeanDefinition 的原始实现类，不能仅通过代理运行时类型筛选。
6. 创建失败不缓存失败对象，清理创建路径。关闭时销毁原始 singleton 目标，不能在代理上查找 Destroy 方法。
7. 失败的外部请求也需要经过统计边界。若 Context 有运行状态校验，安排在被统计的委托调用内部，避免在装饰器外提前抛错而遗漏失败计数。
8. getBeanAccessStats 直接读取装饰器快照，register、start、close 和快照读取不进入计数。

建议 A 保留任务书中的 `register(String, Class<?>, ScopeType)`、`start()`、`getBean(String)`、`getBean(Class<T>)`、`close()` 和 `getBeanAccessStats()`。小组 `main` 中已有独立的 `minispring-project`，但其包路径为 `edu.course.minispring`，尚未接入本 B 工程的 `edu.whu.minispring` 模块。这里提出的 Context、ScopeType 和 DefaultBeanFactory 接线契约尚未在本 B reactor 中实现或联调，不能据此宣称 T11—T13 容器集成已经完成。

## 给 C 的正式模块迁移说明

根工程已经复制 C 原始 `src` 树到标准四模块布局。`MemberC-standalone` 不变，作为原始基线保留。正式模块仅添加两处 Monitored 标注及场地通知参数的 Qualifier，不修改借阅工作流、监听器、短信客户端或业务测试。

- 场地装配注册 VenueStore、校园通知、名称为 emailNotice 的邮件通知和 VenueService。经 VenueOperations 调用 reserve。
- 图书装配注册目录、存储器、两种策略、策略路由、具体工作流、服务、发布器和两种监听器。业务对象 Book 与 BorrowRequest 保持普通领域对象。
- 邮件和短信两套配置仍由 C 完成。短信版注册 LegacySmsClient 和 SmsNoticeAdapter，并让 NoticeListener 获得对应 NoticeSender。
- `BusinessAopCompatibilityTest` 已使用 C 的真实服务做手动装配兼容性验证。它不能替代真实 Context 的 T14 或 T18。

## 联调后必须执行的验收

| 编号 | 真实容器输入 | 必须断言 |
|---|---|---|
| T11 | 注册受监控 Service 和依赖其接口的 Client，启动后只获取 Client | 依赖是 JDK 代理，调用经两层拦截器，目标一次 |
| T11 错误分支 | 按 Service 实现类请求该 Bean | 可读类型错误，提示业务接口 |
| T12 | 按名称成功、按类型成功、缺失名称失败 | 快照为 3、2、1，异常原样传播 |
| T13 | 第一次获取带递归依赖的 Client | 即使内部创建多个 Bean，对外统计仍为 1、1、0 |
| T13 身份 | 多次获取 singleton 和 prototype，调用业务方法 | singleton 对外代理引用相同，prototype 不同，业务调用不增加获取计数 |
| T14 与 T18 | 正式 Context 装配两业务与短信渠道 | 原业务断言及 AOP 轨迹均通过，无 core 业务依赖 |

完成这些测试后再更新阶段报告的验收状态，不把当前替身测试改名后作为真实容器测试结果。
