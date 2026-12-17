# 成员 A 交付说明与接口契约

> 面向 B、C 的交接文档。代码在 `minispring-project/`，设计素材在 `docs/A-框架设计素材.docx`。
> 契约一旦冻结，改动需提前一天在组内通告（对应分工计划第 10 节“接口纪律”）。

## 1. 交付清单

| 路径 | 内容 |
|---|---|
| `minispring-project/pom.xml` | 父工程（release 21、JUnit 5.11.4、surefire 3.5.6）；整合后含四个子模块 |
| `minispring-project/minispring-core/` | 42 个源文件：容器内核 + 4 个注解 + 异常体系 + 两个接缝 + 已整合的 AOP/统计实现 |
| `minispring-project/minispring-tests/` | A 的 21 个测试替身与 5 个测试类；整合后该模块共 19 个测试类、78 项测试 |
| `minispring-project/.gitignore` | 忽略 `target/`、IDE 目录、日志 |
| `docs/A-框架设计素材.docx` | 图 2、图 3、问题/计算/结构模型、框架三处模式、契约、测试证据 |
| `docs/figures/*.png` | 两张图的 PNG（200 dpi），可直接插入总设计文档 |
| `docs/figures/make_figures.py` | 图源脚本，改字重排后可重跑 |
| `docs/构建与测试结果-A.md` | 真实运行记录与逐项测试结果 |

## 2. 快速开始

```bash
cd minispring-project
mvn clean verify          # 构建 + 全部 78 项测试（A 责任范围 17 项）
```

> 整合后默认的 `new MiniApplicationContext()` 已启用接口代理增强与获取统计；A 阶段的 17 项测试
> 在默认装配下仍全部通过。完整结果见 `docs/整合说明与联调验收.md`。

答辩现场演示（不需要 IDE、不需要 JUnit，直接跑一个 main）：

```powershell
# 在仓库根目录（综合大作业/）执行
chcp 65001
java "-Dstdout.encoding=UTF-8" -cp minispring-project/minispring-core/target/classes docs/DefenseDemo.java
```

演示依次覆盖：register 只存定义、start 不预创建、singleton 同一引用、prototype 每次新建、
`@Qualifier` 精确选择、缺失/歧义/循环三类错误信息、关闭时逆序销毁、重复 close 幂等、关闭后拒绝获取。
预期最后一行输出 `java exit=0`，全程无需联网。

最小用法：

```java
try (MiniApplicationContext ctx = new MiniApplicationContext()) {   // 默认已启用 AOP 与统计
    ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
    ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
    ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
    ctx.start();
    VenueOperations service = ctx.getBean(VenueOperations.class);   // 拿到接口代理
    service.reserve("A-801", "教学楼201", "小林");
    System.out.println(ctx.getBeanAccessStats().describe());
}   // close() 自动逆序销毁
```

## 3. 已实现 / 未实现

**已实现（A 的责任范围）**

- 显式注册、定义查找（名称 / 类型可赋值）、名称唯一与重复注册报错
- 状态机 NEW → RUNNING → CLOSED；close 幂等；关闭后拒绝获取
- 唯一 public 构造器 + 构造器参数注入；按类型候选、`@Qualifier` 精确选择；缺失/歧义/类型不兼容分别报错
- 循环依赖检测（完整路径）与创建标记复位；失败对象不入单例缓存
- singleton / prototype 策略；目标对象与对外对象分离存储
- `@Init` / `@Destroy`：次数、逆序销毁、异常后继续清理、prototype 不销毁
- 外观 `MiniApplicationContext`（AutoCloseable）
- 两个扩展接缝：`BeanEnhancer`（B 的代理）、`BeanFactoryDecorator`（B 的统计装饰器）
- `BeanAccessStats`（不可变快照，构造时校验 `total = success + fail`）、`BeanAccessMetrics`

**已由 B / C 交付并在本次整合中接入（2026-12）**

- JDK 动态代理、`@Monitored` 语义、日志与计时拦截器链（B）：`edu.course.minispring.aop`，
  通过 `JdkProxyBeanEnhancer` 接入容器；T09—T13 的边界测试保持通过
- `MetricsBeanFactory` 统计装饰器（B）：`edu.course.minispring.metrics`，接入 `BeanFactoryDecorator`；
  默认上下文已装配
- 场地登记、图书借阅、短信适配器、两套装配（C）：迁入同一 reactor，业务包名不变；T14—T17 保持通过，
  另新增 T14/T18 的真实容器集成测试
- 容器侧 `StateCheckedBeanFactory`：把状态校验放进被装饰链路，关闭后的失败请求也能计入统计

**仍未实现（选做，本组不做）**

- `@Component` 自动扫描、命令模式

## 4. 给成员 B 的接缝（整合后已按此落地）

> 实际接入见 `docs/整合说明与联调验收.md` 第 4 节；下面的示例已改为最终的类名。

### 4.1 接入 AOP

实现 `edu.course.minispring.spi.BeanEnhancer`，在构造容器时传入：

```java
BeanEnhancer aop = new JdkProxyBeanEnhancer();          // 已整合的实现
try (MiniApplicationContext ctx = new MiniApplicationContext(aop)) {
    ...
}
```

约定：

- `enhance(descriptor, target)` 返回 `target` 表示不增强，返回代理表示增强；容器不关心你用哪种代理。
- 容器**无论是否增强都保存目标对象**用于 `@Destroy`；销毁回调不会打到代理上。
- 不要在这里创建对象或注入依赖——`target` 已完成注入与 `@Init`。
- 若类实现了接口却按实现类请求，容器会抛 `BeanTypeMismatchException`（整合后由
  `ContainerAopMetricsIntegrationTest` 与 `VenueContainerIntegrationTest` 在真实容器上断言）。
- `descriptor.implementationClass()` 与 `target.getClass()` 可用于读取 `@Monitored` 与接口列表。

### 4.2 接入访问统计

```java
try (MiniApplicationContext ctx =
             new MiniApplicationContext(aop, MetricsBeanFactory::new)) {   // 已整合的统计装饰器
    ctx.start();
    ...
    BeanAccessStats stats = ctx.getBeanAccessStats();   // 由装饰器提供
}
```

约定：

- 装饰器**只做计数**，不得改变作用域、代理与异常语义；失败必须原样抛出。
- 只有对外 `getBean` 计数；内部依赖递归走未装饰的 `DefaultBeanFactory#getBean`，不会重复计数。
- `getBeanAccessStats()` 通过 `instanceof BeanAccessMetrics` 取值；未装配时返回 `BeanAccessStats.empty()`。
- `BeanAccessStats` 的紧凑构造器已校验不变式，构造非法值会直接抛 `IllegalArgumentException`。

## 5. 给成员 C 的使用要点

- **注册顺序无关**，但同名会报错；所有依赖必须显式注册，框架不会“看到参数类型就自动 new”。
- 需要多个同类型实现时（如 `NoticeSender`），构造器参数必须写 `@Qualifier("emailNotice")`。
- `@Monitored` 标在**实现类的 public 业务方法**上；对外获取请用业务接口类型（`VenueOperations`、`LibraryOperations`）。
- `@Init` / `@Destroy` 必须是 public、无参、void；prototype 不会被容器销毁，需要自行清理。
- 业务数据（`Book`、`BorrowRecord`、回执字符串）直接 `new`，不要注册成 Bean。
- 两套装配（邮件 / 短信）只需在装配入口替换注册的 `NoticeSender` 实现，业务类不用改。

## 6. 错误语义速查

| 场景 | 异常 | 消息中会有什么 |
|---|---|---|
| 名称未注册 | `NoSuchBeanException` | 缺失名称 + 当前已注册名称列表 |
| 依赖类型无候选 | `NoSuchBeanException` | 第几个参数、参数类型、提示“必须显式注册” |
| 同类型多候选 | `AmbiguousBeanException` | 全部候选名称 + `@Qualifier` 提示 |
| `@Qualifier` 名称不存在 | `NoSuchBeanException` | 指定名称 + 已注册列表 |
| `@Qualifier` 类型不兼容 | `DependencyTypeMismatchException` | 名称、实现类、参数类型 |
| 构造器不唯一 / 类不可实例化 | `NoSuitableConstructorException` / `BeanCreationException` | 实际 public 构造器个数 |
| 构造器或 `@Init` 抛异常 | `BeanCreationException` | `cause` 为原始异常 |
| A→B→A 循环 | `CircularDependencyException` | 完整路径，`path()` 可取 |
| 状态非法（注册/获取/重复 start） | `ContainerStateException` | 当前状态 + 允许的状态 |
| 重复注册 | `BeanRegistrationException` | 名称 + 已有定义 |
| 关闭时 `@Destroy` 失败 | `BeanDestructionException` | 失败方法列表 + 原始 cause |
| 按实现类请求已代理 Bean | `BeanTypeMismatchException` | 实际对外类型 + 建议按接口请求 |

## 7. 结构速览

```
edu.course.minispring
├── MiniApplicationContext        外观 + 状态机
├── ScopeType
├── annotation/                   @Qualifier @Init @Destroy @Monitored
├── beans/                        BeanDefinition · Registry · ContainerState
├── factory/                      BeanFactory · DefaultBeanFactory · BeanFactoryDecorator
├── scope/                        Scope · SingletonScope · PrototypeScope
├── lifecycle/                    LifecycleManager
├── spi/                          BeanDescriptor · BeanEnhancer · NoopBeanEnhancer
├── aop/                          ProxyFactory · LogInterceptor · TimerInterceptor · JdkProxyBeanEnhancer
├── metrics/                      MetricsBeanFactory · BeanAccessStats · BeanAccessMetrics
└── exception/                    13 个明确异常
```

## 8. 提交约定

- 分支：`feature/core-A`，通过 PR 合入 `main`；PR 需另一名成员 review 并本地跑过 `mvn clean verify`。
- 变更公共接口（`BeanFactory`、`MiniApplicationContext`、`BeanEnhancer`、`BeanFactoryDecorator`）须提前一天通告。
- 提交信息格式：`feat(core): ...` / `test(core): ...` / `docs(A): ...`。
