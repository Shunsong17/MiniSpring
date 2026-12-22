# B 本轮构建与业务演示执行记录

## 结论

2026 年 12 月 23 日在 Microsoft OpenJDK 21.0.9、Maven 3.9.11、Windows 11 上复核小组 main 基线 f54470f。正式 Java 实现、测试与 POM 沿用该基线，本轮修改限于验证脚本、B 文档和图，不改变既有业务或容器逻辑。

| 验证 | 实际结果 | 原始证据 |
|---|---|---|
| 修复脚本后的独立空缓存构建 | 78 项测试，0 失败、0 错误、0 跳过，BUILD SUCCESS | verified/command.txt、environment.txt、attempt-1.log、test-summary.json、19 份 TEST XML |
| 同一缓存 clean verify 复跑 | 再次 78 项全部通过 | repeat/command.txt、attempt-1.log、test-summary.json 和 XML |
| 场地业务入口 | 退出码 0，回执/登记数/含失败的获取快照均符合预期 | venue.log、demo-results.json |
| 图书邮件入口 | 退出码 0，14/30 天、拒借后记录数和邮件输出符合预期 | library-email.log、demo-results.json |
| 图书短信入口 | 退出码 0，14/30 天、拒借后记录数和短信网关调用符合预期 | library-sms.log、demo-results.json |

演示的关键输出检查只作为入口可运行证据。完整业务语义由自动测试断言，不能用控制台关键词匹配代替 T01—T18。

## 命令与环境

从仓库根目录执行过以下命令，环境与时间以各目录中的原始记录为准。

```powershell
.\scripts\Verify-Clean.ps1 `
  -CacheDirectory 'D:\Codex\work\minispring-b-m2-20261223-verified' `
  -EvidenceDirectory '.\docs\evidence\b-final-20261223\verified' -Attempts 2

.\scripts\Verify-Clean.ps1 `
  -CacheDirectory 'D:\Codex\work\minispring-b-m2-20261223-verified' -ResumeCache `
  -EvidenceDirectory '.\docs\evidence\b-final-20261223\repeat' -Attempts 1
```

脚本调用 Maven 的 clean verify，设置独立 maven.repo.local 和 UTF-8 的 Surefire argLine。verified 首次执行为全新空缓存，日志记录 CacheInitiallyEmpty=True、ResumeCache=False，最终用时约 4 分 37 秒。repeat 使用相同缓存复跑约 7 秒，明确属于缓存已建立后的复现。没有删除或复制用户既有 .m2。

三个业务命令均从 minispring-project 运行，准确参数数组在 demo-results.json。对应 README 的 VenueDemoMain、LibraryDemoMain email、LibraryDemoMain sms，三个进程退出码均为 0。

## 首轮中断和脚本修复

本目录根部的 command.txt、environment.txt、attempt-1.log 和 [中断说明](first-run-note.md) 属于第一次尝试。它使用另一个空缓存，依赖下载后已开始测试，但 PowerShell 将 Java 正常 stderr 转为 ErrorRecord，Stop 偏好令脚本中断，没有收齐验收证据。此轮不记作全量通过。

修复后选择新的 verified 缓存重新从头执行。脚本仅在原生命令管道内调整错误偏好，随后恢复严格模式，仍检查 Maven 退出码、XML 存在性、非零测试数量，以及失败/错误/跳过总数。允许日志写 stderr 没有放宽 Java 测试。

## 日志阅读

T08 有意触发一个销毁异常，验证其他目标仍清理和异常汇总，日志可出现堆栈。PowerShell 捕获 Java stderr 也可能产生 RemoteException 的显示文本。这些内容与 XML 中 errors=0 可以同时存在，不能只检索 Exception 字符串判断通过与否。

本轮 XML 实际解析为 19 类、78 项，failures/errors/skipped 均为 0。旧 evidence 根目录保留早期 48 项结果，本目录分开保存本轮结果，汇总时不要递归混加不同批次。

## 交付边界

这些证据覆盖 B 的构建复核和组内代码集成，不是全组最终 DOCX/ZIP 的打包证明，也不声称其他成员已人工签认。可直接将结果表与环境纳入 C 统稿的最终测试章节。
