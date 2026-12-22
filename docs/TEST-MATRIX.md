# 当前测试方案与任务书映射

针对正式整合工程 `minispring-project/`，基线为 f54470f，共 19 个测试类、78 项。框架最小测试、业务单元、手动代理兼容和真实容器集成分开。旧 evidence 根目录的 48 项属于 B 独立阶段，本轮结果见 [执行证据](evidence/b-final-20261223/README.md)。

## 全量映射

| 类别 | 测试类 | 项数 | 任务书要求与断言 |
|---|---|---|---|
| 容器 | ContainerBasicsTest | 3 | T01—T03，注册/按名/类型获取、单例相同、原型不同、初始化 |
| 容器 | DependencyInjectionTest | 5 | T04—T06，构造器解析、单例复用、歧义、Qualifier 成功/缺失/类型错误 |
| 容器 | CircularDependencyTest | 1 | T07，循环路径、创建标记恢复 |
| 容器 | LifecycleTest | 3 | T08，次数、逆序清理、关闭幂等、原型不自动销毁 |
| 容器异常 | ContainerFailureTest | 5 | 重名不覆盖、缺失、多构造器、关闭后获取、失败恢复 |
| AOP | T09ProxyChainTest | 9 | T09，完整轨迹、一次执行、新上下文、未标记/接口标记、自调用、继承接口、Object |
| AOP | T10ExceptionChainTest | 3 | T10，原异常对象、finally 顺序、失败后下一调用、Error |
| AOP | T11ProxyBoundaryTest | 4 | T11 单元部分，手动接口注入、实现类错误、无接口错误、代理身份 |
| 统计 | T12MetricsTest | 5 | T12 单元部分，2 成功 1 失败、按类型失败、快照、Error、空委托 |
| 统计 | T13MetricsBoundaryTest | 3 | T13 单元部分，测试工厂递归、作用域身份、业务调用不计数 |
| 调用上下文 | InvocationContractTest | 3 | 自定义链、重复 proceed 防护、异常后不可重试、纳秒回调 |
| 业务 | VenueBusinessTest | 3 | T14 业务部分、V01，回执/存储/通知顺序 |
| 业务 | BorrowRulesTest | 9 | T15、L01—L05，借期/状态/拒绝不变式/归还再借/模板扩展 |
| 业务 | BorrowEventTest | 2 | T16，同步通知与审计、订阅者去重 |
| 业务 | SmsNoticeAdapterTest | 3 | T17、L07/L08，参数转发、替换接口、false 转异常 |
| 手动兼容 | BusinessAopCompatibilityTest | 4 | 真实业务手动组合代理、成功/拒绝轨迹和 Qualifier |
| 真实容器 | ContainerAopMetricsIntegrationTest | 8 | T11—T13，注入代理、实现类/无接口错误、目标销毁、快照、关闭后失败、递归、代理身份 |
| 真实容器 | VenueContainerIntegrationTest | 3 | T14、V01/V02，Qualifier、回执/通知/存储、AOP、单例、错误限定名 |
| 真实容器 | LibraryContainerIntegrationTest | 2 | T18、L01/L02/L04—L07，两渠道、AOP、先存后发事件、拒借不变、归还再借 |
| 合计 | 19 类 | 78 | 原始日志与 XML 单独保存 |

T11—T13 同时需要独立机制和正式容器证据。场地演示本身不证明循环依赖检测成功，T07 单独验证该计算规则。

## 从规则推导断言

| 规则 | 测试输入 | 预期 |
|---|---|---|
| total = success + fail | 按名和类型各成功一次，再请求缺失名称 | 快照 3/2/1，异常传播，旧快照不变 |
| 依赖递归不算外部请求 | 获取依赖 Repository 的 ReportService | 对象图完整，快照 1/1/0 |
| 统计不改变代理与作用域 | 各两次获取 singleton 和 prototype，再调用业务 | 单例 same，原型 notSame，业务调用不增加计数 |
| 异常必须保留退出链 | 目标抛预先构造的运行时异常 | 原异常 assertSame，计时和日志 finally 执行 |
| 循环依赖失败后恢复 | A 依赖 B，B 依赖 A | 异常含路径，创建标记复位，不缓存失败对象 |
| 规则拒绝无成功副作用 | 借已借出和维修中的书 | 状态、记录、监听器记录均不变 |
| 短信失败可识别 | pushText 返回 false | 抛 NoticeFailedException |

## 运行命令

从仓库根目录全量执行。

```powershell
mvn -f minispring-project/pom.xml clean verify
```

从 minispring-project 运行 B 的框架和真实容器子集。

```powershell
mvn -pl minispring-tests -am "-Dtest=T09ProxyChainTest,T10ExceptionChainTest,T11ProxyBoundaryTest,T12MetricsTest,T13MetricsBoundaryTest,InvocationContractTest,ContainerAopMetricsIntegrationTest" test
```

Windows 编码及两业务演示命令见 [工程 README](../minispring-project/README.md)。最终以 Surefire XML 的实际数量、failures/errors/skipped 与 Maven 退出码判断。预期异常测试中的日志堆栈可以与成功测试同时出现，仅打包和跳过测试不能充当验收。

## 历史与限制

旧日志不删除，日期和包名反映当时独立工程。新 XML 放在独立目录避免混算。当前无并发、事务、类代理、扫描和数据库测试，相应能力未实现或不在必做范围。
