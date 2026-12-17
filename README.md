# MiniSpring 组员 B 阶段工程

本分支提供 JDK 动态代理、方法拦截器链、Bean 获取统计装饰器和四模块 Maven 构建。业务源码来自组员 C 的 `feature/biz-C`，基线提交为 `d7a9108b06f8d36b643b9fcc37a11ec104d1c275`。

**这是 B 的阶段交付。小组 `main` 已包含 A 的独立工程 `minispring-project`，其包路径为 `edu.course.minispring`。B 的四模块 reactor 使用 `edu.whu.minispring`，目前没有接入该容器，也未把 A 工程纳入本 reactor。** 因此，T11 的真实容器注入，以及 T13 在正式容器内的递归统计，仍保留为联调验收项。现有边界测试使用明确标注的测试替身。当前工程的成功构建不代表 T01—T18 已全部完成。

## 环境和构建

- JDK 21。已验证 Microsoft OpenJDK 21.0.9。
- Maven 3.9。已验证 Maven 3.9.11。
- JUnit Jupiter 5.11.4，Surefire 3.5.2。
- 首次构建需要连接 Maven Central。

在包含本 README 和父 `pom.xml` 的仓库根目录执行。

```powershell
mvn clean verify
```

## 两套业务的准确测试命令

以下命令均在仓库根目录执行。`failIfNoSpecifiedTests=false` 用于允许上游依赖模块没有指定测试，独立测试模块仍会执行对应测试。

```powershell
# 场地登记业务与通知顺序
mvn -pl minispring-tests -am "-Dtest=VenueBusinessTest" "-Dsurefire.failIfNoSpecifiedTests=false" test

# 图书借阅规则、同步事件与短信适配
mvn -pl minispring-tests -am "-Dtest=BorrowRulesTest,BorrowEventTest,SmsNoticeAdapterTest" "-Dsurefire.failIfNoSpecifiedTests=false" test

# 两套真实业务源码与 AOP 的兼容性，当前使用手动装配
mvn -pl minispring-tests -am "-Dtest=BusinessAopCompatibilityTest" "-Dsurefire.failIfNoSpecifiedTests=false" test

# B 的代理、责任链与统计装饰器
mvn -pl minispring-tests -am "-Dtest=T09*,T10*,T11*,T12*,T13*,InvocationContractTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

这些测试以断言验证行为，无需前端、数据库、真实邮件或短信账号。未提供真实容器运行入口。

## 目录与依赖

```text
pom.xml
minispring-core/    注解、BeanFactory、统计装饰器、AOP
demo-venue/         C 的场地源码，补充 Monitored 和 Qualifier
demo-library/       C 的图书源码，补充 Monitored
minispring-tests/   C 的 17 项原有测试与 B 的新增测试
docs/              阶段报告、接口契约、测试映射和图 4
scripts/           空 Maven 缓存验证脚本
MemberC-standalone/ C 的原始独立工程，完整保留用于追溯
```

两个业务模块只依赖 core。测试模块依赖 core 和两个业务模块。core 没有外部依赖，也不导入业务包。根 Maven reactor 不聚合 `MemberC-standalone`，因此原始业务测试不会被重复执行。

## 接口和可观察行为

- `edu.whu.minispring.annotation.Monitored` 标记实现类 public 实例方法，接口上的同名注解不启用增强。
- `ProxyFactory.createProxy(target)` 返回接口代理，未监控对象返回原对象。无接口但需要监控时报清晰异常。
- `ProxyFactory.requireType(bean, type)` 提供具体实现类请求时的可读类型错误，A 应在按类型获取和构造器参数赋值处复用。
- `new ProxyFactory(trace::add)` 将 `log-enter`、`timer-start`、`timer-end`、`log-exit` 写入测试记录器。目标方法的 `target` 标记由测试探针记录。
- `TimerInterceptor` 使用 `System.nanoTime()`，通过 `LongConsumer` 输出耗时。默认 ProxyFactory 将耗时写入 `System.Logger` 的 DEBUG 级别，默认日志配置下可能不显示数值。
- `MetricsBeanFactory` 包装 `BeanFactory`，按名称和按类型的外部请求各统计一次，快照为不可变 `BeanAccessStats`。

正式容器接入步骤见 [A B C 接口契约](docs/API-CONTRACT.md)。测试范围见 [测试映射](docs/TEST-MATRIX.md)。

本阶段交接入口为 [组员 B 阶段报告](docs/组员B阶段报告.md)，另附 [三处模式证据](docs/PATTERNS-B.md)、[图 4](docs/FIGURE-4.md)、[C 分支审查记录](docs/REVIEW-C.md) 和 [AI 辅助说明](docs/AI-ASSISTANCE.md)。

## 空依赖缓存验证

脚本创建独立缓存，不删除用户已有的 `.m2`。指定的缓存目录需为空，日志和 XML 汇总保存在传入的证据目录。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/Verify-Clean.ps1 -CacheDirectory D:\Codex\work\minispring-fresh-cache -EvidenceDirectory D:\Codex\work\minispring-fresh-evidence
```

Linux 或其他环境可直接指定一个新目录。

```bash
mvn -B -ntp -Dmaven.repo.local=/tmp/minispring-fresh-cache clean verify
```

本轮实际执行的完整命令、环境和结果保存在 `docs/evidence`，阶段报告区分实际结果与后续计划。

独立源码目录中已逐项执行上述四组测试命令，分别执行 3、14、4、27 项，随后全量执行 48 项，均无失败、错误或跳过。命令及日志摘要见 `docs/evidence/commands-and-results.json`。空缓存验证首次下载因连接重置失败，其恢复过程单独记录，不能与已有缓存构建混为一项结果。

## 已知限制

仅保证任务书规定的单线程场景。仅支持 JDK 接口代理，无类代理、扫描、事务或自调用增强。拦截器记录器属于测试和诊断接口，传入回调必须正常返回。未标记方法与 Object 方法不增强。监控方法需通过业务接口暴露才能由外部调用。四个注解中 Init、Destroy、Qualifier 的容器解释由 A 实现，本阶段只交付注解定义及场地参数标注。

阶段报告为组内统稿素材，未生成最终小组设计 DOCX 或最终提交总 ZIP。个人贡献率沿用计划目标 33%，尚未进行全组实际贡献率确认。
