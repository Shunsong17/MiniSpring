# MiniSpring 组员 B 交付报告

本报告按分工表 B-01 至 B-07 汇总组员 B 的代码、测试、图和技术文档素材，供组内最终设计文档统稿。组员 B 为谢昊峰，GitHub 账号为 `xhf1234`。复核日期为 2026 年 12 月 23 日，基于小组 `main` 提交 `f54470f`。

## 一 当前结论

B 的注解、JDK 动态代理、日志与计时责任链、Bean 获取统计装饰器已接入统一工程 `minispring-project/`。A 提供容器机制，C 提供场地和图书业务，小组提交 `cea1ceb` 完成整合。本轮主要完成最新提交复核、B 文档、图 4、空缓存构建及演示证据，并修复验证脚本将 Java 正常 stderr 日志误判为错误的问题。

早期 B 独立工程包名为 `edu.whu.minispring`，当前 AOP 为 `edu.course.minispring.aop`，统计为 `edu.course.minispring.metrics`。旧报告中的“等待 A 接入”和“48 项测试”已过期。本报告替代这些结论，历史实现仍可在 Git 中追溯。

## 二 分工与完成对照

| 工作包 | 当前成果 | 验证与交付 |
|---|---|---|
| B-01 | @Monitored 运行时注解，实现类 public 实例方法匹配 | Monitored、ProxyFactory，T09 |
| B-02 | JDK 接口代理、无接口监控错误、实现类请求类型错误、接口依赖注入代理 | ProxyFactory、JdkProxyBeanEnhancer，T11 单元及容器测试 |
| B-03 | 独立调用上下文、日志外层和计时内层、异常解包、目标执行防重 | MethodInvocation、两个拦截器，T09、T10、InvocationContractTest |
| B-04 | BeanFactory 统计装饰器、成功/失败计数、不可变快照、递归不重复计数 | MetricsBeanFactory，T12、T13 和容器测试 |
| B-05 | JDK 21 多模块构建、JUnit 5、Surefire、CI、README、空缓存验证脚本 | 本轮构建证据、脚本修复与复测 |
| B-06 | T09—T13、无接口异常、业务兼容与真实容器复核 | 27 项框架边界、4 项业务兼容、8 项 AOP/统计集成，另核对 C 的 5 项业务集成 |
| B-07 | 图 4、三处模式证据、正式接口、测试矩阵、AI 说明和阶段报告 | 本目录文档、PNG 与图源 |

AOP 代码位于 `minispring-project/minispring-core/src/main/java/edu/course/minispring/aop/`，统计位于同级 `metrics/`。测试在 `minispring-tests/src/test/java/`。测试按实际归属汇报，不将全组整合工作都算作 B 的独立贡献。计划贡献率为 33%，最终数值应由全组依据代码、测试、文档和工时确认。

## 三 设计实现

### 代理和容器职责

DefaultBeanFactory 负责定义查找、依赖解析、创建、作用域和生命周期。目标初始化后经过 BeanEnhancer，由 JdkProxyBeanEnhancer 调用 ProxyFactory。单例缓存最终对外对象，生命周期管理器保存原始目标，因此接口注入获得代理，销毁回调仍在目标对象上执行。

按类型获取先以注册实现类选择唯一候选，再校验最终对象是否可赋值。JDK 代理实现业务接口，不能赋值为业务实现类。因此 VenueOperations、LibraryOperations 等接口是对外获取和注入的类型，按实现类请求代理对象会明确失败。

### 责任链与异常

每次调用新建 MethodInvocation，按 LogInterceptor → TimerInterceptor → 目标方法嵌套执行。完整测试轨迹为 `log-enter → timer-start → target → timer-end → log-exit`。target 是测试探针，生产拦截器记录其余四步。

日志包住计时和目标调用。计时用 nanoTime，排除外层日志开销，但包括计时区间内的反射和链推进。正常或异常时两个 finally 均按嵌套次序退出。InvocationTargetException 在反射边界解包，测试比较原异常对象身份。目标开始前设置执行标记，异常后也不能从同一上下文重试目标。

### 获取统计边界

外部链路为 `Context → MetricsBeanFactory → StateCheckedBeanFactory → DefaultBeanFactory`。按名称和类型分别委托一次。DefaultBeanFactory 内部递归解析依赖，不重新进入外层装饰器，所以一次外部获取即使构造多个依赖也只计一次。

快照满足 `totalRequests = successfulRequests + failedRequests`。注册、启动、关闭、读取快照和业务调用不计数。启动后发生的缺失、类型错误及关闭后请求计为失败。启动前装饰链尚未建立，请求不计入统计并得到零快照。

### 与 C 业务协作

场地业务通过 Qualifier 选邮件通知，reserve 经接口代理增强。图书业务由 LibraryOperations.borrow 进入代理，随后协作模板方法、借阅策略、状态对象、事件观察者和短信适配器。B 的通用机制不需要修改借阅规则或通知监听器主体。

## 四 测试和构建

工程包含 19 个测试类、78 项测试。环境、准确命令、Surefire XML、原始日志和三个业务演示结果见 [本轮执行记录](evidence/b-final-20261223/README.md)。本轮使用 Microsoft OpenJDK 21.0.9 与 Maven 3.9.11。

从仓库根目录执行全量构建：

```powershell
mvn -f minispring-project/pom.xml clean verify
```

独立 Maven 缓存验证使用：

```powershell
.\scripts\Verify-Clean.ps1 `
  -CacheDirectory 'D:\Codex\work\minispring-b-m2-20261223-verified' `
  -EvidenceDirectory '.\docs\evidence\b-final-20261223\verified'
```

首次执行选择空缓存；复跑选择新目录或明确加 -ResumeCache。脚本不清理用户原有 .m2。只有真实执行非零测试、failures/errors/skipped 均为零并以 BUILD SUCCESS 退出才记录通过。[测试矩阵](TEST-MATRIX.md) 包含任务书映射。

## 五 可交给 C 的素材

- [正式 API 契约](API-CONTRACT.md)
- [代理、责任链与装饰器证据](PATTERNS-B.md)
- [图 4 及 PNG/Mermaid/Python 图源](FIGURE-4.md)
- [测试矩阵和本轮执行证据](TEST-MATRIX.md)
- [AI 辅助开发说明](AI-ASSISTANCE.md)

本轮完成 B 的报告与技术素材，不代表全组最终 DOCX、贡献率和 ZIP 打包已经完成。最终总文档、其他成员总结和打包由 C 按分工统稿。

## 六 已知限制

- 单线程语义，统计和并发首次创建单例没有并发安全保证。
- 仅 JDK 接口代理，不支持类代理、自调用增强、事务或切点表达式。
- 轨迹和耗时回调应正常返回，回调本身抛错可能影响原异常。
- 初始化后增强失败的目标仍会在关闭时清理，失败对象不会作为最终对象缓存。
- 无自动扫描、字段/Setter/集合注入和值类型/Optional 依赖解析。
- 短信使用模拟组件。通知失败不回滚已完成借阅，规则拒绝则在变更前抛出。
- 无 Web 或数据库，业务数据保存在内存中。

## 七 个人总结

### 设计实现总结

本阶段我负责框架扩展与质量部分，主要完成代理、拦截器责任链和 Bean 获取统计，并与容器及业务应用联调。代理依据实现类 public 方法上的 `@Monitored` 标记决定是否增强，通过 JDK 动态代理提供业务接口。每次调用新建 `MethodInvocation`，按日志外层、计时内层推进，目标最多执行一次。反射异常在调用边界解包，确保原业务异常继续传递，两个拦截器也能执行退出处理。

统计装饰器包装 `BeanFactory`，按对外获取请求统计成功、失败和总数。内部依赖解析不经过装饰器，避免重复计数。整合后，代理由容器接入并缓存，接口注入获得代理，销毁仍作用于目标对象。T09—T13 和真实容器测试覆盖调用顺序、异常、统计和代理身份。本轮使用 JDK 21 执行全量构建，78 项测试通过，三个业务演示入口也运行成功。

### 体会

这项工作让我更明确地理解了模式与职责边界的关系。代理关注业务方法调用，责任链组织多层增强，装饰器统计 Bean 获取。它们可以组合，但观察对象不同。把日志和计时写进业务方法会分散通用逻辑，把计数放进递归创建流程则会混淆外部请求和内部依赖。依赖业务接口可以让调用方透明使用代理，也有利于隔离通知实现的变化。

我还认识到，单元测试与真实容器测试需要互相补充。代理单测通过不能说明容器确实把代理注入依赖，业务演示成功也不能证明循环依赖和失败恢复正确。针对规则设计可观察断言，才能说明实现是否满足约定。整合后同步更新报告也很重要，否则已完成的功能可能仍被文档描述为待接入。今后增加能力时，我会先确认变化所在的边界，再补测试、验证构建并更新限制说明。
