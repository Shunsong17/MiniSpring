# B 负责的三处设计模式证据

> **整合后状态（2026-12-18）**：AOP 与统计已通过 A 的接缝并入 `minispring-project/`，包名改为
> `edu.course.minispring.aop` / `.metrics`，真实容器的注入与缓存已有容器集成测试覆盖。
> 最新验收见 [`整合说明与联调验收.md`](整合说明与联调验收.md)；本文件保留 B 阶段表述。

本文件供 C 整理最终十一处模式矩阵。当前代码已验证代理、责任链、装饰器自身的行为，真实容器的注入与缓存仍需 A 接入。

| 模式 | 解决的问题 | 关键类型 | 可观察执行证据 | 收益与代价 |
|---|---|---|---|---|
| 代理 | 通过业务接口调用时统一加入方法监控，保持业务方法主体集中于业务 | ProxyFactory、JDK Proxy、Monitored、VenueOperations、LibraryOperations | T09 验证返回对象为 JDK 代理、返回值一致、目标只执行一次。T11 验证手动传入 Client 的接口代理仍执行增强 | 与在每个业务方法内复制日志和计时相比，监控规则可以集中修改。代价是只能暴露接口，具体实现类请求需要清晰报错，自调用不会经过代理 |
| 责任链 | 把日志、计时拆成独立步骤，并支持正常与异常路径的嵌套退出 | MethodInterceptor、MethodInvocation、LogInterceptor、TimerInterceptor | T09 的完整轨迹为 `log-enter → timer-start → target → timer-end → log-exit`。T10 验证原异常对象和两个 finally。InvocationContractTest 添加自定义拦截器并验证推进顺序 | 与在一个 InvocationHandler 中写死全部逻辑相比，各步骤可以单独测试和复用。代价是必须管理游标、每次调用新建上下文，并约束目标最多执行一次 |
| 装饰器 | 保留工厂的查找和创建职责，同时统计外部获取请求 | BeanFactory、MetricsBeanFactory、BeanAccessStats | T12 让按名和按类型请求各成功一次、缺失请求失败一次，快照为 3/2/1。T13 的测试工厂内部查找两次，对外仍计一次 | 与直接修改工厂的每条创建路径相比，统计逻辑集中在同接口包装层。代价是所有对外入口必须经过包装层，内部依赖解析必须保留原工厂引用 |

## 一次正常调用的执行模型

1. 调用方持有业务接口代理，调用受监控方法。
2. ProxyFactory 对照实现类 public 实例方法上的 Monitored，为本次调用创建 MethodInvocation。
3. LogInterceptor 记录进入，再通过 proceed 进入 TimerInterceptor。
4. TimerInterceptor 记录开始并读取 nanoTime，再推进到真实目标方法。
5. 目标执行一次后，计时和日志按嵌套次序退出。返回值原样向外传递。

异常路径在反射边界解包 InvocationTargetException，将原始运行时异常对象向外传播。两个拦截器的 finally 保持相同退出顺序。图源见 [图 4](FIGURE-4.md)。记录回调用于测试与诊断，调用方应保证回调正常返回。

## 一次 Bean 获取的执行模型

Context 的外部 getBean 进入 MetricsBeanFactory，total 增加一次，然后委托原工厂。成功返回时增加 successful，抛出异常或 Error 时增加 failed，异常继续传播。原工厂递归解析依赖时直接调用自己的解析入口。读取快照不增加请求数。

统计口径是 Bean 获取请求。业务方法调用及其成功、失败不会改变 Bean 获取计数。该实现在任务书规定的单线程场景下使用。

## 课程材料对应

本阶段核对了工作区中的以下源码，未把教程完整工程复制进成果仓库。

- 第七次作业的 `proxy/ProxySupport.java` 与 `StudentHandler.java` 提供 JDK 处理器、反射解包和 Object 身份语义的参考。本实现补充了注解匹配、拦截器链与 finally 异常路径。
- 第九次课演示工程的 `around/AroundRecordAspect.java` 展示环绕调用。本项目按任务书使用 JDK 反射实现机制，没有引入 Spring 或 AspectJ 依赖。
- 第四次作业的 `ApplicationCheckChain.java` 展示按序组织检查器。本项目使用可推进的调用上下文，以支持嵌套退出逻辑。
- 第六节课结构型模式工程的 `DeliveryDecorator.java` 与 `GiftWrapDecorator.java` 展示同接口组合委托，本项目将其用于工厂获取统计。

课程路径相对于工作区，精确目录可在本机按上述文件名查找。它们用于设计参考，最终规范以任务书为准。
