# MiniSpring 组员 B 阶段报告

> **整合后状态（2026-12-18）**：B 的代理、拦截器与统计装饰器已并入 `minispring-project/`，
> 包命名为 `edu.course.minispring.aop` 与 `.metrics`；“尚未接入 A 容器”的阶段结论已不适用。
> 最新集成结果见 [`整合说明与联调验收.md`](整合说明与联调验收.md)。

日期为 2026-12-16，账号为 xhf1234，工作分支为 feature/aop-B。职责依据为大作业任务书与《小组任务分工与实施计划》中 B-01 至 B-07。

本地工程位于大作业目录的 MiniSpring-B。代码已发布到本人 fork 的 `feature/aop-B`，也已进入小组仓库 `Shunsong17/MiniSpring` 的 `feature/aop-B` 和 `main`。小组 `main` 集成提交为 `d8675f537e984cf0d7890646ff8a8befea11afc0`。保留 C 的原始提交与分支，不对 C 的 Draft PR 执行合并。

## 本阶段结论

B 的代理、责任链、获取统计装饰器、四模块构建与阶段文档已具备独立验证结果。当前全量执行 48 项测试，包含 C 原有 17 项和 B 新增 31 项，0 失败、0 错误、0 跳过。具体命令与结果见 docs/evidence 和 TEST-MATRIX.md。

**小组 `main` 已包含 A 的独立工程 `minispring-project`，包路径为 `edu.course.minispring`。B 的四模块工程使用 `edu.whu.minispring`，尚未与该容器工程接线，也未把 A 工程纳入 B 的 Maven reactor。T11、T12、T13 的正式容器链路以及 C 的 T14、T18 完整集成仍未验收。当前测试通过不代表全组 T01—T18 全部完成。**

## 工作范围与完成状态

| 工作包 | 本阶段成果 | 状态 |
|---|---|---|
| B-01 | Monitored 运行时方法注解，识别实现类 public 实例方法 | 独立完成并测试 |
| B-02 | JDK ProxyFactory，无接口监控报错，具体实现类请求可读错误 | 代理边界完成，容器自动注入待 A |
| B-03 | MethodInvocation、两个拦截器、每调用新上下文、反射异常解包、目标最多一次 | 独立完成并测试 |
| B-04 | BeanFactory、MetricsBeanFactory、不可变 BeanAccessStats，成功失败统计 | 装饰器完成，真实工厂接线待 A |
| B-05 | JDK 21 四模块父 POM、JUnit 5、Surefire、README、CI 配置与空缓存验证脚本 | 本机通过，从空缓存开始并在网络失败后重跑成功 |
| B-06 | T09—T13 对应单元及边界测试、无接口异常、4 项 C 业务 AOP 适配测试 | T09/T10 独立验收，其余完整容器验收待联调 |
| B-07 | 图 4、三处模式证据、测试矩阵、API 契约、AI 说明、C 代码审查记录 | 已提供 Markdown 及 Mermaid 图源 |

## 技术实现与关键决定

实现包沿用 C 的 `edu.whu.minispring`。根工程含 minispring-core、demo-venue、demo-library、minispring-tests 四模块。core 仅使用 JDK，不引用业务模块，也不引入 Spring 或 Guice。C 的 MemberC-standalone 保留原样，不加入根 reactor。

代理匹配实现方法上的 Monitored，日志位于外层、计时位于内层，正常轨迹为 `log-enter → timer-start → target → timer-end → log-exit`。目标异常通过 InvocationTargetException 解包，保持原运行时异常对象和退出顺序。计时使用 nanoTime，默认耗时数值写入 System.Logger 的 DEBUG 级别。

统计放在 BeanFactory 的同接口包装层，按名、按类型各委托一次。失败请求也计数，快照满足 `total = successful + failed`。内部递归应留在未装饰工厂中。当前用可观察的测试工厂验证此边界，正式工厂是否正确遵循边界需要 A/B 联调确认。

三处模式的问题、关键类、执行证据和收益代价见 [PATTERNS-B.md](PATTERNS-B.md)，AOP 执行模型见 [FIGURE-4.md](FIGURE-4.md)。

## C 分支适配与接口交付

基线为 C 的 feature/biz-C 提交 `d7a9108b06f8d36b643b9fcc37a11ec104d1c275`。复制其业务及测试源码到正式四模块，只在 VenueService.reserve 和 LibraryService.borrow 上添加 Monitored，并给 VenueService 的通知构造参数添加 `Qualifier("emailNotice")`。未修改原业务工作流、状态、策略、监听器和第三方短信客户端。

新增兼容性测试验证场地回执和通知、限定注解、图书成功借阅完整增强轨迹，以及规则拒绝后的 finally 和无新增记录。审查范围与非事务性通知限制见 [REVIEW-C.md](REVIEW-C.md)。

已交付可编译的 B 公共 API 与给 A 的接线步骤，见 [API-CONTRACT.md](API-CONTRACT.md)。这些是本分支提出的契约，尚未得到其他组员签认。未提供占位 DefaultBeanFactory，未替代 A 实现容器。

## 验证方法

在工程根目录使用 `mvn clean verify` 运行全部测试。README 另给出两套业务、业务 AOP 和 B 框架测试的独立命令。测试均使用 JUnit 断言，检查轨迹、对象身份、调用次数、状态和计数，未使用打印结果充当通过依据。

环境为 Microsoft OpenJDK 21.0.9、Maven 3.9.11，JUnit 5.11.4，Surefire 3.5.2。证据目录保存实际命令、环境和日志，最终以其中真实执行记录为准。测试先行的早期失败和业务适配修正过程见 [TEST-MATRIX.md](TEST-MATRIX.md)，AI 参与和人工确认边界见 [AI-ASSISTANCE.md](AI-ASSISTANCE.md)。

独立复制目录中实际执行了 README 的四组选择测试，数量分别为场地 3、图书 14、业务 AOP 4、B 框架 27，随后再次全量 clean verify 得到 48 项通过。此过程使用已有 Maven 依赖缓存。另行建立空缓存运行，首轮因下载 zstd-jni 依赖连接重置失败，原始日志保留在 fresh-cache-first-attempt.log。恢复过程与最终状态另见 [执行证据说明](evidence/README.md)。

同一新建缓存补齐下载后，从 clean 重跑完整 reactor，于 21:59:47 +08:00 构建成功，48 项全部通过。此缓存没有从用户既有 .m2 复制依赖，属于空缓存首次尝试加后续恢复的完整验证过程。

## 已知限制与后续工作

- 仅覆盖任务书规定的单线程使用场景。JDK 接口代理不支持具体类代理和自调用增强，未标记方法与 Object 方法不增强。
- 测试记录回调应正常返回，抛错回调可能影响原异常传播。默认生产记录器使用 JDK 日志。
- Init、Destroy、Qualifier 仅提供注解定义与业务标注，解释和执行职责由 A 实现。
- 等待 A 提供正式容器后，在真实 Context 上补齐 T11—T13，核对生命周期顺序、原始目标与最终代理缓存、失败请求计数及内部递归。
- 配合 C 完成 T14/T18 的正式装配与短信配置复核，然后重跑完整 reactor。尚未制作最终小组 DOCX、最终总 ZIP，也未合并 C 的 Draft PR。

## 个人总结草稿

以下供组员 B 本人阅读确认后改写，不表示本人已签认的学习经历。

本阶段围绕两条执行边界开展实现。方法调用边界需要保持业务接口、返回值与异常语义，同时统一加入日志和计时。通过 JDK 动态代理找到实现方法，再用独立调用上下文推进拦截器，能够明确说明每一步由谁负责。日志放外层、计时放内层，使进入与退出按嵌套关系对应，正常与异常路径都可以由完整轨迹验证。反射包装异常需要在机制边界解包，原异常对象身份也应纳入断言。

获取统计的困难在于定义一次请求。外部获取一个 Bean 可能触发多个内部依赖查找，因此计数应围绕公开入口组织。装饰器让统计与创建解耦，但必须让内部递归保留原工厂引用。测试中用内部查找次数与外部快照同时断言，可以定位重复计数风险。后续仍需把同一断言放进正式容器，验证真实装配遵守契约。

这些工作表明，模式的价值需要通过对象协作和可观察行为解释。代理聚焦业务接口调用，装饰器聚焦工厂获取，责任链处理方法执行前后的嵌套步骤。拆分后测试更清晰，同时增加了接口和接线约束。后续将重点核对代理缓存、接口注入和销毁目标，并依据真实联调结果更新报告。贡献率暂沿用计划目标 33%，最终应结合全组提交、测试、文档采纳和实际工时确认。
