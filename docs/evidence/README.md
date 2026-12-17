# 真实执行证据

执行日期为 2026-12-16，时区为 Asia/Shanghai。

## 全量与分组测试

`commands-and-results.json` 记录在独立源码复制目录执行的六组命令、退出码、测试数和日志 SHA-256。复制时排除 target 与 IDE 文件，使用本机已有 Maven 依赖缓存。四组选择测试各执行 3、14、4、27 项，前后两次全量均执行 48 项。日志中的测试数均为 0 失败、0 错误、0 跳过。

`test-summary.json` 和 `TEST-*.xml` 来自最后一次独立目录全量执行。XML 保留实际测试套件属性与 testcase 结果，删除了仅含本机 JVM 路径的 properties 节点，原始 XML 仍位于本机该目录的 target/surefire-reports。`environment.txt` 记录 JDK 与 Maven 版本。

## 从空 Maven 缓存开始的验证

首次使用独立新空目录 `D:\Codex\work\minispring-b\maven-empty-20261216` 执行下列命令，没有复制本机 .m2 的内容，也没有删除用户既有缓存。

```powershell
mvn -B -ntp "-Dmaven.repo.local=D:\Codex\work\minispring-b\maven-empty-20261216" clean verify
```

首轮在 jar 插件下载 `com.github.luben:zstd-jni:1.5.5-11` 时发生连接重置，构建失败。记录见 `fresh-cache-first-attempt.log`。随后使用脚本的 ResumeCache 参数，在同一新建缓存中补齐缺失下载并从 clean 重新执行全部模块。成功命令及开始时间见 `fresh-cache-retry-command.txt`，最终日志为 `clean-verify.log`，于 21:59:47 +08:00 完成，48 项测试全部通过。对应汇总为 `fresh-cache-test-summary.json`。

因此，实际结果是从空缓存开始、网络失败后继续使用该缓存重跑成功。未声称首次网络下载一次成功。缓存中依赖均由 Maven Central 获取，额外用于诊断网络的 curl 下载未复制进该缓存。

更新脚本的日志编码处理后，又以 ResumeCache 执行一轮验证，命令与结果保存在 `script-recheck-command.txt`、`script-recheck.log`。ResumeCache 模式明确记录初始缓存非空，不能单独作为新空缓存证据。

## 失败记录与迁移审计

`tdd-business-red.log` 是添加业务监控注解前的实际失败结果，全量 48 项中 4 失败、0 错误。它用于说明新增兼容性测试确实能够识别缺失标注，最终验收结果见全量成功日志。

`c-baseline-audit.json` 对比 C 原始 src 与正式模块，共 35 个原文件。33 个逐字节一致，只有 VenueService.java 和 LibraryService.java 因增加监控及限定注解而改变，没有遗漏文件。新写的 B 框架和兼容性测试在原始文件数量之外。

早期 PowerShell 5 的日志文件为 UTF-16，归档时仅转换为 UTF-8，未修改测试内容。部分早期 native 输出中的中文路径已经出现乱码，原有内容保留，ASCII 命令、模块状态、测试数和时间仍可核对。最终脚本显式设置 Java 输出为 UTF-8 并归档 UTF-8 日志。

## 范围限制

这些证据覆盖本阶段已存在的 48 项测试。T11—T13 的正式 Context 接线和 T14/T18 完整容器装配尚未执行，不能用本目录证明它们已验收。GitHub Actions 配置已经提供，远端执行状态应以 Actions 页面为准。
