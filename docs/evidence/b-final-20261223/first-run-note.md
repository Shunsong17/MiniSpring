# 首轮验证脚本中断记录

首轮使用独立空缓存 `D:\Codex\work\minispring-b-m2-20261223-final`。依赖已完成下载并进入测试，但 Windows PowerShell 5.1 把 Java 正常日志写入 stderr 的输出包装成 ErrorRecord，脚本的 Stop 偏好使管道提前终止。此轮未收齐全量报告，不作为通过证据。

本轮修正仅在 Maven 原生命令执行期间允许正常 stderr，仍以原进程退出码及 Surefire XML 检查结果，错误/跳过不放宽。修正后重新选择全新缓存运行。原始命令和中断前的 attempt-1.log 保存在本目录，最终证据单独位于 verified/。
