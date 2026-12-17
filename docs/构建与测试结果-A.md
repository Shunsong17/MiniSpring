# 成员 A 构建与测试结果（真实运行记录）

> **整合后状态（2026-12-18）**：本文件保留 A 阶段的 17 项测试记录。整合后工程共 **78 项测试**
> （A 17 + B 31 + C 17 + 真实容器集成 13）全部通过，最新命令与结果见
> [`整合说明与联调验收.md`](整合说明与联调验收.md)。

> 本文件记录成员 A 交付物在**本机真实执行**的结果，供设计文档“测试方案及真实执行结果”一章引用。
> 所有数字来自 `mvn clean verify` 退出码与 surefire 报告（`minispring-tests/target/surefire-reports/`），未做任何修饰。

## 1. 环境

| 项目 | 值 |
|---|---|
| 操作系统 | Windows 11（10.0.22631） |
| JDK | Temurin 25.0.4（编译目标 `--release 21`，产出字节码版本 21） |
| Maven | Apache Maven 3.9.16 |
| JUnit | Jupiter 5.11.4 + Platform Launcher 1.11.4 |
| 构建插件 | compiler 3.15.0 / surefire 3.5.6 / jar 3.5.0 |

说明：任务书要求 JDK 21 环境。本机安装的是 JDK 25，父工程通过 `maven.compiler.release=21` 强制生成
Java 21 字节码，源码未使用任何 22+ 语法。若评审环境为 JDK 21，构建行为一致；这一点属于**已知环境差异**，
应在设计文档的“测试环境”中如实写明。

## 2. 命令与结果

在 `minispring-project` 目录执行：

```bash
mvn clean verify
```

结果：

```
Reactor Summary:
MiniSpring Project ................................. SUCCESS
MiniSpring Core .................................... SUCCESS
MiniSpring Tests ................................... SUCCESS

Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

`mvn` 退出码为 **0**。

## 3. 逐项结果

| 类 | 测试方法 | 对应编号 | 耗时(s) | 结果 |
|---|---|---|---|---|
| ContainerBasicsTest | t01_registerThenGetByNameAndInterfaceType | T01 | 0.003 | PASS |
| ContainerBasicsTest | t02_singletonReturnsSameExposedObjectAndInitializesOnce | T02 | 0.001 | PASS |
| ContainerBasicsTest | t03_prototypeCreatesNewInstanceEachTime | T03 | 0.002 | PASS |
| DependencyInjectionTest | t04_constructorDependencyResolvedAndSingletonReused | T04 | 0.002 | PASS |
| DependencyInjectionTest | t05_ambiguousCandidatesWithoutQualifier | T05 | 0.002 | PASS |
| DependencyInjectionTest | t06_qualifierSelectsExactCandidate | T06 | 0.002 | PASS |
| DependencyInjectionTest | t06_qualifierWithUnknownNameReportsMissing | T06 | 0.003 | PASS |
| DependencyInjectionTest | t06_qualifierWithIncompatibleTypeReportsTypeMismatch | T06 | 0.003 | PASS |
| CircularDependencyTest | t07_circularDependencyReportsPathAndResetsMarkers | T07 | 0.030 | PASS |
| LifecycleTest | t08_initDestroyOrderAndIdempotentClose | T08 | 0.002 | PASS |
| LifecycleTest | t08_destroyFailureContinuesAndReports | T08 | 0.022 | PASS |
| LifecycleTest | t08_initFailureExcludedFromDestroyPlan | T08 | 0.002 | PASS |
| ContainerFailureTest | duplicateRegistrationRejected | 异常① | 0.002 | PASS |
| ContainerFailureTest | getBeanAfterCloseRejected | 异常② | 0.003 | PASS |
| ContainerFailureTest | registerAfterStartRejected | 额外 | 0.001 | PASS |
| ContainerFailureTest | getBeanBeforeStartRejected | 额外 | 0.001 | PASS |
| ContainerFailureTest | missingDependencyReportedInsteadOfNull | 额外 | 0.002 | PASS |

合计：5 个测试类，17 个测试方法，0 失败 0 错误 0 跳过。

## 4. 复核方式

```bash
cd minispring-project
mvn clean verify                     # 全量构建 + 测试
mvn -pl minispring-tests test        # 只跑测试（依赖已安装时）
cat minispring-tests/target/surefire-reports/*.txt   # 逐类结果
```

## 5. 关于控制台中的 SEVERE 日志

执行 `t08_destroyFailureContinuesAndReports` 时，控制台会打印一条 `SEVERE` 级别的堆栈。
这是**预期行为**，不是测试失败：该测试故意让一个 `@Destroy` 抛异常，框架按设计记录日志、
继续清理其余单例，并把失败汇总为 `BeanDestructionException` 抛出。断言已覆盖：

- `EventLog` 中 `destroy-failing` 之后仍出现 `destroy-two`（证明继续清理）；
- 异常消息包含失败 Bean 名称；
- 异常的 `cause` 是原始的 `IllegalStateException`（证明未吞掉原因）。

## 6. 未覆盖项（如实记录）

以下内容不属于成员 A 的责任范围，尚**未**验证，不能计入 A 的测试结论：

- T09—T13：代理、拦截器链、访问统计（成员 B）；
- T14—T18：场地登记、图书借阅、短信适配、集成（成员 C）；
- 选做的 `@Component` 扫描与命令模式：本组未实现。
