# Member C 第一阶段开发与集成清单

## 独立验证结果

Windows 11，OpenJDK 21.0.2，IDEA 自带 Maven 3.9.11，JUnit Jupiter 5.11.4，Surefire 3.5.2。

请在仓库根目录使用 JDK 21 和 Maven 3.9.11 运行以下命令。

```powershell
Set-Location MemberC-standalone
mvn clean verify
```

本机使用已有 Maven 依赖缓存。最终构建为 **BUILD SUCCESS**。已核对 `minispring-tests/target/surefire-reports/TEST-*.xml` 中的 4 个测试类，17 项通过，失败 0，错误 0，跳过 0。下表中的方法均已执行。

| 编号 / 情境 | 测试类 | 测试方法 |
|---|---|---|
| T14 业务部分 / V01 | VenueBusinessTest | `v01RegistersAndEmailsExactReceipt`、`savesBeforeSendingAndNotifiesBeforeReturning`、`campusSenderKeepsOneNoticePerRegistration` |
| T15 / L01、L02 | BorrowRulesTest | `l01StudentBorrowsFor14Days`、`l02TeacherBorrowsAnotherBookFor30Days`、`routerSelectsTheInjectedStrategy` |
| T15、T16 / L03、L04 | BorrowRulesTest | `l03RejectsRepeatLoan`、`l04RejectsMaintenanceLoan` |
| T15 / L05 与边界 | BorrowRulesTest | `l05ReturnAndReborrowSwitchesPolicyOnEveryRequest`、`rejectsReturnOfAvailableBook`、`rejectsReturnOfMaintenanceBook`、`templateUsesExtensionOnlyAfterStateCheck` |
| T16 / 同步事件与订阅 | BorrowEventTest | `publishesAfterSavingAndBeforeReturning`、`eachSubscriberRunsOnceEvenIfRegisteredTwice` |
| T17 / L07、L08 | SmsNoticeAdapterTest | `forwardsRecipientAndMessageExactlyOnce`、`l07SwitchesChannelByAssemblyOnly`、`l08MapsFalseToNoticeFailureWithoutRetry` |

## 已完成功能与设计

- **C-01**　`VenueService.reserve` 依次保存记录、生成回执、通知负责人并返回回执。`getRegisteredCount` 查询总数。邮件与校园通知分别记录调用。
- **C-02**　`LibraryOperations.borrow(BorrowRequest)` 按图书编号查找并借出，返回不可变记录。`returnBook(String)` 归还。B01—B06 已验证，B07 已提供业务接口。拒绝操作保持图书状态、历史记录、事件、邮件及审计不变。
- **C-03**　邮件与短信只需替换 `LibraryFixture` 的构造参数。任务书未指定联系地址与文案，模拟收件人沿用借阅者标识，短信样例直接使用模拟手机号。消息格式为 `借阅成功:图书编号:借期N天`。
- **C-04**　上表覆盖本轮独立业务测试。两个业务模块各自定义 `NoticeSender`，包名分别以 `demo.venue`、`demo.library` 结尾。仅测试模块同时引用二者。所有装配均为测试手动装配。

| 模式 | 代码与可验证行为 |
|---|---|
| 策略 | `BorrowPolicyRouter.select` 每次按身份选取 `StudentPolicy` 或 `TeacherPolicy`，调用 `loanDays` 返回 14 或 30 天。L05 交替借还 6 轮。 |
| 状态 | `Book.borrow/returnBook` 委托 `BookState.onBorrow/onReturn`。内部类 `AvailableState`、`BorrowedState`、`MaintenanceState` 各自决定下一状态或抛出异常。 |
| 模板方法 | `AbstractBorrowWorkflow.execute` 固定借出、存记录、发事件的顺序。`CampusBorrowWorkflow.calculateDays` 调用策略。测试替换该步骤，验证拒借时不会计算借期。 |
| 观察者 | `BorrowEventPublisher.addListener/publish` 同步分发同一事件。`NoticeListener.accept` 与 `AuditListener.accept` 分别通知、审计，额外订阅者核对发布时机。 |
| 适配器 | `SmsNoticeAdapter.send` 组合调用 `LegacySmsClient.pushText`，false 映射为 `NoticeFailedException`。模拟客户端保留 final 和唯一公开无参构造器，包内构造器仅配置网关结果。失败独立测试，不做借阅回滚。 |

## 待真实框架集成

1. **等 A** 提供 `minispring-core` 坐标、包名、`MiniApplicationContext` 的 `register/start/getBean/close`、`ScopeType.SINGLETON`、`@Qualifier` 和创建失败异常契约。补测缺失 Bean 依赖和多个 public 构造器。
2. **等 B** 提供正式父 POM、模块依赖、`@Monitored` 及日志和计时轨迹的断言方式。迁移标准 `src` 树，沿用小组 POM，无需带入临时父工程、`.tools` 或 `target`。
3. **场地** 显式注册存储器、两个通知实现和服务为单例。在 `VenueService` 的通知参数添加 `@Qualifier("emailNotice")`，在实现方法 `reserve` 添加 `@Monitored`。通过 `VenueOperations` 验证 V02 及完整 T14。
4. **图书** 参照 `LibraryFixture` 显式注册目录、存储器、策略、路由、具体工作流、服务、发布器和监听器为单例。邮件版注册邮件发送器，短信版改注册客户端和适配器，每套只提供一个图书通知实现。启动后获取目录并放入样例书，向同一发布器注册两个监听器各一次，保留测试探针在测试侧。
5. 在 `LibraryService.borrow` 添加 `@Monitored`，通过 `LibraryOperations` 验证 B07、L06、T18。断言 `log-enter → timer-start → target → timer-end → log-exit` 和目标仅执行一次，再用正式工程全量验证。
