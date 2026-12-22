# B 负责的三处设计模式证据

本文件描述正式整合工程，供 C 直接整理最终十一处模式矩阵。代码位于 minispring-project，AOP 包为 edu.course.minispring.aop，统计包为 edu.course.minispring.metrics。详细结果见 [本轮证据](evidence/b-final-20261223/README.md)。

## 模式矩阵

| 模式 | 问题 | 主要类和关键方法 | 当前执行证据 | 收益与代价 | 替代方案与取舍 |
|---|---|---|---|---|---|
| 代理 | 通过业务接口统一监控，避免每个业务方法重复记录 | ProxyFactory.createProxy、JdkProxyBeanEnhancer.enhance、@Monitored、业务接口 | T09 检查返回值与目标一次；T11 容器测试证明 Client 构造器依赖实际为代理，具体实现类请求报错 | 保留业务接口与主体逻辑，集中监控；需要接口，存在反射开销和自调用限制 | 在业务里逐个插入日志简单，但散落且容易漏。类代理可覆盖更多类型，增加依赖与机制，不符合本次 JDK 接口代理范围 |
| 责任链 | 将多项增强分离并按嵌套顺序退出 | MethodInterceptor.invoke、MethodInvocation.proceed、LogInterceptor、TimerInterceptor | T09 完整五步轨迹，T10 原异常与两层 finally，InvocationContractTest 额外链节点与防止目标重复执行 | 单独测试与组合步骤；须管理游标、独立上下文、调用约束 | 单个 InvocationHandler 写死所有逻辑容易起步，新增增强会集中改动。这里以可推进链组织，默认代理固定装配两层 |
| 装饰器 | 在保留工厂行为的前提下统计外部获取 | BeanFactory、MetricsBeanFactory.getBean、snapshot、BeanAccessStats | T12 快照 3/2/1；T13 真实容器递归创建仍为 1/1/0；单例/原型和代理身份不变 | 计数集中，工厂仍负责查找创建；所有外部入口须经过装饰器，内部递归须避开外层 | 在工厂每个方法和递归路径插入计数容易重复，继承默认工厂又增加实现耦合。组合包装只依赖接口 |

## 一次正常业务调用

1. Context 完成目标创建、依赖注入和初始化，再经增强器创建 JDK 代理。
2. singleton 缓存同一个最终代理，其他 Bean 按接口依赖也拿到代理。
3. 用户调用业务接口，ProxyFactory 反查实现方法上的 Monitored。
4. 本次 MethodInvocation 先进入日志，再进入计时，最后反射调用真实目标一次。
5. 计时 finally、日志 finally 依次退出，返回同一个业务结果。

完整轨迹为 `log-enter → timer-start → target → timer-end → log-exit`。目标抛运行时异常时反射包装被解开，原异常对象按同样的退出路径传播。图见 [图 4](FIGURE-4.md)。

## 一次 Bean 获取

公开链为 `Context → MetricsBeanFactory → 状态检查 → DefaultBeanFactory`。total 先增加，成功返回记 successful，其他退出记 failed，异常和 Error 继续传播。原工厂内部构造器解析直接递归到自身，避免把依赖数混入外部请求数。

启动前链未建立，失败不计数。启动后含关闭后的失败都计数。读取快照、业务方法调用、注册、启动和关闭不计。快照不可变，保证单线程语义。

## 四模型中的 B 部分

| 模型 | B 部分的说明 |
|---|---|
| 问题模型 | 统一日志/计时与 Bean 访问统计，保持业务规则、返回值、异常、作用域与生命周期 |
| 计算模型 | 实现方法有注解且有业务接口才增强；无标记直接调用；无接口需增强则失败。外部一次请求记一次 total，成功/失败互斥，各次调用独立上下文，目标最多一次 |
| 执行模型 | 初始化 → 代理 → 缓存 → 接口调用 → 日志 → 计时 → 目标 → finally 逆序退出；获取走统计，内部依赖避开统计 |
| 结构模型 | Context 组合增强器和装饰器，工厂负责创建，代理依赖业务接口，链依赖 MethodInterceptor，统计依赖 BeanFactory |

## 课程材料对应

此前 B 阶段核对过第七次作业 ProxySupport/StudentHandler 的动态代理、第九次课 AroundRecordAspect 的环绕调用、第四次作业 ApplicationCheckChain 的有序处理、第六节结构型模式 DeliveryDecorator/GiftWrapDecorator 的同接口委托。正式工程按任务书采用 JDK 机制，没有引入 Spring/AspectJ，也没有复制教程完整工程。
