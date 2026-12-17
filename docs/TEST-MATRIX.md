# 测试范围与任务书映射

> **整合后状态（2026-12-18）**：本文件是 B 阶段的测试矩阵，保留作历史记录。整合后测试模块共
> 19 个测试类 / 78 项测试，新增真实容器集成 13 项（T11—T14、T18）；包与命令已变化，最新映射见
> [`整合说明与联调验收.md`](整合说明与联调验收.md) 与 `minispring-project/README.md`。

测试均位于 `minispring-tests/src/test/java`，根构建通过 Surefire 执行。框架边界测试中的 Factory 和 RecursiveFactory 是仅供测试的工厂，未进入生产源码。

| 测试类 | 方法数 | 验证内容 | 任务书映射与阶段状态 |
|---|---|---|---|
| T09ProxyChainTest | 9 | 固定顺序、一次执行、新上下文、未标记方法、接口单独标注、自调用、继承接口、Object 方法 | T09 已独立验证 |
| T10ExceptionChainTest | 3 | 原运行时异常对象、finally 顺序、失败后下一调用、Error 解包 | T10 已独立验证 |
| T11ProxyBoundaryTest | 4 | 手动注入接口代理、实现类错误、无接口错误、代理身份 | T11 的代理边界通过，真实容器注入待 A 联调 |
| T12MetricsTest | 5 | 2 成功 1 失败、按类型失败、不可变快照、Error、空委托 | T12 装饰器单元部分通过，Context 接线待 A |
| T13MetricsBoundaryTest | 3 | 委托工厂内部递归、singleton/prototype 身份、业务调用不计数 | T13 装饰器边界通过，正式工厂递归待 A |
| InvocationContractTest | 3 | 可扩展责任链、重复 proceed 防护、异常目标不可重试、纳秒耗时 | B 的补充机制测试 |
| BusinessAopCompatibilityTest | 4 | 场地通知、Qualifier、借阅成功轨迹、拒绝借阅 finally | C 业务与 B 代理的手动装配兼容测试，尚非完整 T14/T18 |
| VenueBusinessTest | 3 | 场地回执、通知顺序、校园通知 | C 原有测试，T14 业务部分和 V01 |
| BorrowRulesTest | 9 | 借期、状态、拒绝操作、不变式、模板扩展点 | C 原有测试，T15、L01—L05 |
| BorrowEventTest | 2 | 同步事件顺序、订阅者去重 | C 原有测试，T16 |
| SmsNoticeAdapterTest | 3 | 参数转发、渠道替换、false 映射异常 | C 原有测试，T17、L07/L08 业务部分 |

以上共 48 项。B 新增 31 项，C 原有 17 项。最终以实际执行汇总和 `TEST-*.xml` 为准。

T01—T08 归 A，本阶段未实现也未宣称通过。T11、T12、T13 的完整 Context 链路和 T14、T18 的正式容器装配尚未执行。没有用 `@Disabled` 的空测试占据这些验收项。

## 从规则推导断言

计数不变式 `totalRequests = successfulRequests + failedRequests` 由 T12 的成功、失败和 Error 三类请求验证。T13 进一步让委托内部发生两次查找，同时断言外层只记一次，证明计数位置与外部边界一致。

一次方法调用应只执行一次目标，且异常时两层退出逻辑仍执行。T09 记录完整正常轨迹，T10 比较异常对象身份并断言异常轨迹，InvocationContractTest 再次调用同一个上下文时必须拒绝重复执行。

## 测试先行记录

先建立可编译 API 骨架和测试，再运行红灯验证。初始统计及调用上下文骨架抛出未实现异常，因此早期日志同时出现断言失败和未实现错误。它们不是最终验收结果。

业务适配先补测试并修正测试中误用的存储器方法名，然后得到 4 项断言失败、0 错误。添加业务注解后，全部测试转绿。保留原始红灯日志供追溯，最终通过结果单独保存。
