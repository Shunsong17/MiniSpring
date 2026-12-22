# MiniSpring 组员 B 交付报告

本报告按分工表 B-01 至 B-07 汇总组员 B 应交的代码、测试、图和技术文档素材，供组内最终设计文档统稿。组员 B 为谢昊峰，GitHub 账号为 `xhf1234`。复核日期为 2026 年 12 月 23 日，基于小组 `main` 提交 `f54470f`。

## 一 当前结论

B 的注解、JDK 动态代理、日志与计时责任链、Bean 获取统计装饰器已接入统一工程 `minispring-project/`。A 提供容器创建与装配机制，C 提供两套业务，小组提交 `cea1ceb` 完成整合。本轮保留现有生产代码，完成最新提交复核、当前交付文档、图 4、独立空缓存构建与演示证据，并修复验证脚本误将 Java 正常 stderr 当作失败的问题。

早期 B 独立工程包名为 `edu.whu.minispring`，当前 AOP 为 `edu.course.minispring.aop`，统计为 `edu.course.minispring.metrics`。此前“等待 A 接入”和“48 项测试”的结论已过期，本报告替代旧结论。历史过程仍保存在 Git 和原始日志中。

## 二 分工与完成对照

| 工作包 | 当前成果 | 验证与交付 |
|---|---|---|
| B-01 | @Monitored 运行时方法注解，实现类 public 实例方法匹配 | Monitored、ProxyFactory，T09 |
| B-02 | JDK 接口代理、无接口监控错误、实现类请求类型错误、依赖注入最终代理 | ProxyFactory、JdkProxyBeanEnhancer，T11 单元和真实容器测试 |
| B-03 | 独立调用上下文、日志外层与计时内层、异常解包、目标执行防重 | MethodInvocation、两个拦截器，T09、T10、InvocationContractTest |
| B-04 | 同接口包装 BeanFactory，总数/成功/失败统计，不可变快照，内部递归不重复计数 | MetricsBeanFactory，T12、T13 和真实容器统计 |
| B-05 | JDK 21 四模块父子 POM、JUnit 5、Surefire、CI、README、空缓存验证脚本 | 本轮构建与演示原始证据，脚本修复及复测 |
| B-06 | T09—T13、无接口错误、业务 AOP 兼容及正式容器联调 | 27 项框架边界、4 项业务兼容、8 项容器 AOP/统计集成，另复核 C 的 5 项业务容器集成 |
| B-07 | 图 4、三处模式矩阵、当前接口契约、测试章素材、AI 说明和交付报告 | 本目录 Markdown、图 4 PNG 和生成脚本 |

AOP 代码位于 `minispring-project/minispring-core/src/main/java/edu/course/minispring/aop/`，统计位于同级 `metrics/`。测试位于 `minispring-tests/src/test/java/`。测试数量按用途分类，小组整合工作保留各自归属。B 的计划贡献为 33%，最终比例须结合全组实际采纳的代码、测试、文档和工时确认。

## 三 设计实现

### 代理与容器职责

DefaultBeanFactory 负责定义查找、依赖解析、创建、作用域和生命周期。目标初始化后经过 BeanEnhancer，JdkProxyBeanEnhancer 再交给 ProxyFactory。单例缓存最终对外对象，生命周期管理器保存原始目标，因此接口注入能得到代理，销毁回调能在原始目标执行。

按名获取精确选择定义。按类型获取依据注册实现类选择唯一候选，然后检查最终对外对象是否满足类型。JDK 代理实现业务接口，不能赋值为业务实现类，因此通过 VenueOperations、LibraryOperations 获取和注入，具体类请求已代理对象会得到明确错误。

### 责任链与异常

每次调用新建 MethodInvocation，按 LogInterceptor → TimerInterceptor → 目标嵌套执行。完整测试轨迹为 `log-enter → timer-start → target → timer-end → log-exit`。target 为测试探针，正式拦截器产生其余四条事件。

日志覆盖计时拦截器和业务调用。计时使用 nanoTime，排除外层日志进入和退出开销，仍包含计时区间内的反射与链路推进开销。正常与异常均通过 finally 逆序退出。InvocationTargetException 在反射边界解包，测试比较原运行时异常对象身份。目标开始前设置已执行标记，异常后也不能使用同一上下文重试目标。

### 统计边界

公开链路为 `Context → MetricsBeanFactory → StateCheckedBeanFactory → DefaultBeanFactory`。按名与按类型请求各记一次。工厂内部解析依赖递归到自身，不绕回外层，因此获取一整个对象图仍只算一次外部请求。

快照满足 `totalRequests = successfulRequests + failedRequests`。注册、启动、关闭、读快照和业务调用不计数。启动后缺失、类型错误和关闭后失败均计数。启动前获取链尚未建立，失败不计数，返回零快照。统计反映获取请求，与新建对象数和业务调用数分开。

### 与 C 业务协作

场地业务通过 Qualifier 选择邮件通知，reserve 经接口代理增强。图书业务从 LibraryOperations.borrow 进入代理，内部由模板方法固定流程、策略计算借期、状态对象控制操作、观察者处理成功事件、短信适配器转换第三方调用。B 的监控与获取统计保持业务规则不变。

## 四 测试和构建

全项目为 19 个测试类、78 项。准确命令、执行结果、环境、Surefire XML、日志和三个演示证据见 [本轮执行记录](evidence/b-final-20261223/README.md)。本轮使用 Microsoft OpenJDK 21.0.9 与 Maven 3.9.11，直接验证任务书指定的 JDK 21。

从仓库根目录可运行下面的命令。

```powershell
mvn -f minispring-project/pom.xml clean verify

.\scripts\Verify-Clean.ps1 `
  -CacheDirectory 'D:\Codex\work\minispring-b-m2-20261223-verified' `
  -EvidenceDirectory '.\docs\evidence\b-final-20261223\verified'
```

复跑空缓存验证应选择一个新的空目录，也可明确用 -ResumeCache 恢复已有下载。脚本不会清空用户原有 .m2。首轮中断和修复后验证分开留证，不把下载成功或仅打包成功计作测试通过。

## 五 可交给 C 的素材

- [当前 API 契约](API-CONTRACT.md) 可用于接口与框架执行模型。
- [三处模式证据](PATTERNS-B.md) 可直接并入十一处模式矩阵。
- [图 4](FIGURE-4.md) 含正常和异常两条路径、PNG、Mermaid 图源与 Python 生成脚本。
- [测试矩阵](TEST-MATRIX.md) 和 [本轮真实结果](evidence/b-final-20261223/README.md) 可用于测试章节。
- [AI 说明](AI-ASSISTANCE.md) 区分工具执行证据与本人确认。

本轮交付为 B 的代码复核与设计素材补齐。最终小组 DOCX 的封面、全组贡献率、A/C 个人总结和总 ZIP 由 C 按分工统稿，本文不声称完成了全组最终打包。

## 六 已知限制

- 单线程语义，统计和并发首次创建单例没有并发安全保证。
- 仅 JDK 接口代理，无类代理、自调用增强、事务和切点表达式。接口未声明的方法无法通过该接口调用。
- 轨迹和耗时回调应正常返回，回调自身抛错可能影响原异常。
- 初始化后增强失败的目标仍在关闭时清理，失败 Bean 不缓存为最终对外对象。
- 无自动扫描、字段/Setter/集合注入和值类型/Optional 依赖解析。
- 短信为模拟组件，通知失败不回滚借阅。规则拒绝与通知阶段失败具有不同的副作用边界。
- 无 Web 或数据库，业务数据保存在内存中。

## 七 个人总结草稿

以下供 B 本人核对后用于个人总结，不表示已经人工签认的学习经历，也不虚构工时、课堂表现或组内签字。

这部分实现围绕两类边界组织。对象创建后，代理决定业务接口调用是否附加监控。调用方继续依赖业务接口，日志和计时通过独立拦截器组合。执行顺序需要同时说明进入与退出，日志在外层、计时在内层，对应测试中的完整轨迹。反射包装异常需要解包，调用方才能收到业务本身的错误。每次调用独立上下文和目标执行标记，也使异常后的重复推进受到约束。

另一类边界是外部获取。一个服务可能依赖多个对象，如果计数散落在内部创建路径，就会混淆请求数和对象数。装饰器保留工厂的查找与创建职责，在公开入口记录一次请求。单元测试验证包装行为，真实容器测试验证递归路径、代理身份和生命周期协作，两类证据共同支撑结论。接口整合以后，报告同样需要更新，避免代码已经接入而文档仍写着待联调。

代理、责任链和装饰器分别处理接口调用、嵌套增强步骤和获取入口，可以组合使用。后续增加监控、通知渠道或并发支持时，应先明确变化属于哪个边界，再推导断言、运行回归、更新文档与构建记录。这样的交付过程也有助于发现普通演示覆盖不到的脚本与集成问题。
