# MiniSpring

《软件开发框架与设计模式实践》综合大作业：一个功能有限、机制清晰的 Java IoC/AOP 框架，以及用它装配的
场地登记（`demo-venue`）与图书借阅（`demo-library`）两个业务示例。

框架不依赖 Spring / Guice；`minispring-core` 只使用 JDK，且不导入任何业务包。

## 模块与依赖方向

```text
minispring-project/
├── pom.xml              父工程（release 21、JUnit 5.11.4、Surefire 3.5.6）
├── minispring-core/     容器与 AOP 内核（无外部依赖）
├── demo-venue/          场地登记：只依赖 minispring-core
├── demo-library/        图书借阅：只依赖 minispring-core
└── minispring-tests/    测试模块：依赖 core 与两个 demo（demo 为 test scope）

demo-venue、demo-library、minispring-tests  →  minispring-core  →  仅 JDK
```

包名说明：内核为 `edu.course.minispring`（容器、AOP、统计与异常），业务模块保留
`edu.whu.minispring.demo.venue` / `.library`，测试分别位于
`edu.course.minispring.tests` 与 `edu.whu.minispring.demo.*`。模块之间只通过公开 API 与注解耦合。

### 内核结构

| 包 | 职责 |
|---|---|
| `edu.course.minispring` | `MiniApplicationContext` 外观与状态机、`ScopeType` |
| `...annotation` | `@Qualifier`、`@Init`、`@Destroy`、`@Monitored`（均 RUNTIME） |
| `...beans` | `BeanDefinition`、`BeanDefinitionRegistry`、`ContainerState` |
| `...factory` | `BeanFactory`、`DefaultBeanFactory`、`BeanFactoryDecorator` |
| `...scope` | `Scope` 策略接口、`SingletonScope`、`PrototypeScope` |
| `...lifecycle` | `LifecycleManager`：`@Init` / `@Destroy` 与逆序清理 |
| `...spi` | `BeanDescriptor`、`BeanEnhancer`、`NoopBeanEnhancer` |
| `...aop` | `ProxyFactory`（JDK 接口代理）、`LogInterceptor`、`TimerInterceptor`、`MethodInvocation`、`JdkProxyBeanEnhancer` |
| `...metrics` | `MetricsBeanFactory`（统计装饰器）、`BeanAccessStats`、`BeanAccessMetrics` |
| `...exception` | 明确的框架异常（重复注册、缺失、歧义、循环、状态、类型、销毁失败等） |

默认的 `new MiniApplicationContext()` 已启用接口代理增强与 Bean 获取统计；需要关闭某项能力时使用
`MiniApplicationContext(enhancer, decorator)` 传入 `NoopBeanEnhancer.INSTANCE` 或
`BeanFactoryDecorator.identity()`。

## 环境与构建

- JDK：目标 **21**（`maven.compiler.release=21`）。JDK 21 及以上均可构建；CI 使用 Temurin 21。
- Maven：3.9+。
- 测试：JUnit Jupiter 5.11.4，Surefire 3.5.6。
- 首次构建需要 Maven Central；本机已有依赖时可加 `-o` 离线构建。

在 `minispring-project` 目录执行：

```powershell
mvn clean verify                 # 编译 + 全部 78 项测试
mvn -o clean verify              # 离线（依赖已缓存时）
```

预期结果：`Tests run: 78, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。

> 本仓库在 JDK 25 + Maven 3.9.16 下实际执行上述命令通过；因 `release=21`，产出字节码版本为 21，
> 与任务书要求的 JDK 21 目标一致。CI 工作流 `.github/workflows/verify.yml` 在 Temurin 21 上执行同一命令。

组员 B 在 2026 年 12 月 23 日使用 Microsoft OpenJDK 21.0.9、Maven 3.9.11 完成独立空缓存复核，
78 项测试全部通过。原始日志与 XML 见 [执行记录](../docs/evidence/b-final-20261223/README.md)。

### Windows 控制台中文

`chcp 65001` 只切换控制台代码页，不会自动改变 Java / Maven 的输出编码，只执行它仍可能乱码。
PowerShell 5.1 下建议整套命令这样写（`-o` 可去掉）：

```powershell
chcp 65001
$env:MAVEN_OPTS = '-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8'
mvn -o clean verify "-DargLine=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
```

- 最后的 `-DargLine=...` 必须作为**一个带引号的参数**传入；它让 Surefire 子进程（中文测试显示名）
  也按 UTF-8 输出。实测这样能看到 `Tests run: 3, ... -- in T01—T03 注册、获取与作用域语义`，总数为 78。
- cmd.exe 的写法：`chcp 65001`，`set "MAVEN_OPTS=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"`，
  再运行上面的 `mvn`（`-DargLine` 参数保持不变）。
- 如果在 PowerShell 里把输出接给 `Select-String` / `Tee-Object` 等管道，再执行
  `[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)`，否则 PowerShell 仍可能按旧代码页解码。
- 在 IntelliJ 的运行控制台里 `chcp` 不生效：请在终端运行，或把 IDE 的控制台/文件编码设为 UTF-8。
- 拿不准结果时，以 `minispring-tests/target/surefire-reports/TEST-*.xml` 为准（XML 自带 UTF-8 声明）。

## 运行演示（面向验收）

先打包一次（跳过测试以节省时间）：

```powershell
cd minispring-project
mvn -q -DskipTests package
```

Windows 用分号分隔 classpath；Linux / macOS 把 `;` 换成 `:`。控制台编码按上一节执行；下面命令已带
`-Dstdout.encoding` 与 `-Dstderr.encoding`。漏掉后者时，拦截器日志行（`信息: log-enter`）仍可能乱码。

```powershell
# 场地登记：注册 → 启动 → 通过 VenueOperations 调用 → 打印回执、存储、通知与统计
java "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -cp "minispring-core/target/classes;demo-venue/target/classes" `
     edu.whu.minispring.demo.venue.VenueDemoMain

# 图书借阅（模拟邮件渠道）
java "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -cp "minispring-core/target/classes;demo-library/target/classes" `
     edu.whu.minispring.demo.library.LibraryDemoMain email

# 图书借阅（短信适配器渠道）：只替换注册的通知实现，工作流与监听器不变
java "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -cp "minispring-core/target/classes;demo-library/target/classes" `
     edu.whu.minispring.demo.library.LibraryDemoMain sms
```

若在 PowerShell 中通过 `|` 管道查看输出，请先执行
`[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)`；直接运行最稳妥。

演示中可直接观察：`start()` 后已初始化单例数为 0（按需创建）；对外类型是 `jdk.proxy…$Proxy…`；
`@Qualifier("emailNotice")` 选中邮件通知、校园通知保持为空；`@Monitored` 方法经过日志与计时拦截器；
`getBeanAccessStats()` 只统计对外请求；按实现类请求代理 Bean 会得到提示业务接口的
`BeanTypeMismatchException`。

## 测试组织与常用命令

测试覆盖任务书 T01—T18 与异常测试：

| 范围 | 测试类 | 方法数 |
|---|---|---|
| 容器基础与作用域（T01—T03） | `ContainerBasicsTest` | 3 |
| 构造器注入与 `@Qualifier`（T04—T06） | `DependencyInjectionTest` | 5 |
| 循环依赖（T07） | `CircularDependencyTest` | 1 |
| 生命周期（T08） | `LifecycleTest` | 3 |
| 异常路径 | `ContainerFailureTest` | 5 |
| 代理与拦截器边界（T09—T11） | `InvocationContractTest`、`T09ProxyChainTest`、`T10ExceptionChainTest`、`T11ProxyBoundaryTest` | 19 |
| 统计装饰器边界（T12—T13） | `T12MetricsTest`、`T13MetricsBoundaryTest` | 8 |
| 业务单元测试（T14—T17） | `VenueBusinessTest`、`BorrowRulesTest`、`BorrowEventTest`、`SmsNoticeAdapterTest` | 17 |
| 业务与 AOP 手动装配兼容 | `BusinessAopCompatibilityTest` | 4 |
| 真实容器集成（T11—T14、T18） | `ContainerAopMetricsIntegrationTest`、`VenueContainerIntegrationTest`、`LibraryContainerIntegrationTest` | 13 |
| **合计** | **19 个测试类** | **78** |

常用子集（`-am` 会同时构建依赖模块）：

```powershell
# 成员 A：容器内核 T01—T08 与异常测试
mvn -pl minispring-tests -am "-Dtest=ContainerBasicsTest,DependencyInjectionTest,CircularDependencyTest,LifecycleTest,ContainerFailureTest" test

# 成员 B：AOP 与统计装饰器
mvn -pl minispring-tests -am "-Dtest=T09ProxyChainTest,T10ExceptionChainTest,T11ProxyBoundaryTest,T12MetricsTest,T13MetricsBoundaryTest,InvocationContractTest" test

# 成员 C：两套业务规则
mvn -pl minispring-tests -am "-Dtest=VenueBusinessTest,BorrowRulesTest,BorrowEventTest,SmsNoticeAdapterTest" test

# 真实容器集成：AOP 注入、递归统计、两套业务
mvn -pl minispring-tests -am "-Dtest=ContainerAopMetricsIntegrationTest,VenueContainerIntegrationTest,LibraryContainerIntegrationTest" test
```

（父 POM 已配置 `failIfNoSpecifiedTests=false`，因此 `-Dtest=…` 在未包含该测试的上游模块中会跳过而不是失败。）

## 行为约定（与任务书对应）

- **注册**：`register(name, implClass, scope)` 只保存 `BeanDefinition`，不创建对象；只允许 NEW 状态；重名立即报错且不覆盖。
- **启动**：`start()` 进入 RUNNING；不预创建单例；首次获取或解析依赖时才创建。
- **查找**：按名称精确匹配；按类型以“注册实现类可赋值给请求类型”判定；0 候选报缺失，多候选报歧义。
- **依赖注入**：每个 Bean 必须恰有一个 public 构造器；按类型候选，多个候选时必须用 `@Qualifier` 精确选择；不得注入 null；不支持值类型与 `Optional` 参数。
- **循环依赖**：检测 A → B → A 并打印完整路径，不自动解决；失败后创建标记复位，失败对象不进入单例缓存。
- **作用域**：singleton 缓存最终对外对象（增强后为同一代理）；prototype 每次创建新对象并初始化，容器不销毁。
- **生命周期**：`@Init` / `@Destroy` 必须 public、无参、void；销毁按初始化完成顺序逆序执行；某个销毁失败后继续清理其余单例并汇总异常；成功初始化的 singleton 目标最多销毁一次。
- **AOP**：`@Monitored` 标在实现类的 public 方法上；`ProxyFactory` 通过接口方法反查实现方法并固定安装日志（外）+ 计时（内）两层拦截器；未标记方法与 `Object` 方法不增强；无接口却需增强时报告清晰异常。
- **统计**：`getBeanAccessStats()` 只统计对外的 `getBean`（按名称和按类型各一次）；内部依赖递归走未装饰工厂，不计数；读取快照不计；`start()` 后的失败请求也计数（包括关闭后的请求；启动前获取链路尚未建立，该阶段的失败不计入，返回零值快照）；快照不可变且满足 `total = successful + failed`。

## 已知限制

- 只保证单线程语义；统计不是并发计数器，多个线程同时首次创建同一 singleton 不保证只创建一个实例。
- 只支持“恰好一个 public 构造器”的构造器注入；不支持字段注入、Setter 注入、集合注入、值类型与 `Optional` 参数。
- JDK 接口代理：被增强的类必须实现业务接口；不支持类代理、自调用增强、切点表达式、事务。
- 无 `@Component` 扫描（任务书选做项未实现）；无 BeanPostProcessor 体系与父子容器。
- `@Init` / `@Destroy` 通过 `getMethods()` 发现，方法注解不随继承传递；子类覆盖父类注解方法时需自行标注。
- 若增强阶段失败，目标对象已完成初始化并进入销毁计划，会在 `close()` 时被清理；这是“优先释放资源”的取舍。
- 短信渠道使用 `LegacySmsClient` 的模拟实现，不访问真实网关；通知失败时抛出 `NoticeFailedException`，借阅不做回滚。
- 业务演示为控制台式程序，不包含 Web 界面或数据库。

## 分工与文档

- 成员 A（35%）：容器内核、T01—T08 与异常测试、图 2 / 图 3、框架侧三处模式。
- 成员 B（33%）：JDK 代理与拦截器链、统计装饰器、T09—T13、图 4、阶段报告。
- 成员 C（32%）：场地登记与图书借阅业务、T14—T17、短信适配、图 1。

设计与验收材料在仓库根目录 `docs/`：总设计素材、四张图、测试映射、接口契约、各成员阶段报告与
`整合说明与联调验收.md`（本次整合的记录与真实测试结果）。任务书与分工计划也在仓库根目录。
