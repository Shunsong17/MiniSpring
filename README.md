# MiniSpring 综合大作业仓库

最终可提交工程是 **[minispring-project/](minispring-project/)**（四模块 Maven reactor：`minispring-core`、
`demo-venue`、`demo-library`、`minispring-tests`）。构建、演示与测试命令见
[minispring-project/README.md](minispring-project/README.md)。

## 仓库内容

| 路径 | 说明 |
|---|---|
| `minispring-project/` | 最终工程：容器内核 + AOP/统计 + 两套业务 + 测试 |
| `docs/` | 设计文档素材、图、测试映射、接口契约、各成员阶段报告、整合记录 |
| `docs/figures/` | 图 1—图 4 的 PNG 与绘制脚本 |
| `scripts/Verify-Clean.ps1` | 空 Maven 缓存验证脚本（构建 + 测试证据） |
| `.github/workflows/verify.yml` | CI：Temurin 21 上执行 `mvn clean verify` |
| `MiniSpring_综合大作业任务书.docx` | 任务书 |
| `MiniSpring_小组任务分工与实施计划.docx` | 小组分工与实施计划 |
| [docs/个人总结报告-吴诗祺.docx](docs/个人总结报告-吴诗祺.docx) | 成员 A 个人总结报告（含可并入设计文档的设计实现总结及体会；[Markdown 源稿](docs/个人总结报告-吴诗祺.md)） |

## 一键验证

```powershell
cd minispring-project
mvn clean verify
```

当前真实结果：`Tests run: 78, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。
其中 65 项来自三位成员的原有测试，13 项是整合后新增的真实容器集成测试（T11—T14、T18）。

Windows 下若中文输出乱码，只执行 `chcp 65001` 不够；按
[minispring-project/README.md](minispring-project/README.md) 的“Windows 控制台中文”一节设置
`MAVEN_OPTS` 与 `-DargLine`，演示命令同时保留 `-Dstdout.encoding` / `-Dstderr.encoding`。

## 整合说明

本次整合把三条交付线合并为一个可构建工程：

- A：`edu.course.minispring` 容器内核、T01—T08、异常测试、图 2 / 图 3；
- B：代理与拦截器、统计装饰器（整合后位于 `edu.course.minispring.aop` / `.metrics`）、T09—T13；
- C：场地登记与图书借阅业务、T14—T17、短信适配。

B 的 AOP 与统计通过 A 预留的 `BeanEnhancer` / `BeanFactoryDecorator` 接缝接入容器，
C 的业务模块与测试迁入同一 reactor；原 B 阶段 reactor 与 C 的 `MemberC-standalone`
已合并进 `minispring-project/` 并从工作树移除，历史版本仍保留在 git 提交中
（C 原始基线为 `d7a9108`）。整合细节、接口变化与逐项验收结果见
[docs/整合说明与联调验收.md](docs/整合说明与联调验收.md)。答辩问答见
[docs/答辩问答库.md](docs/答辩问答库.md)，按成员/业务改造/运行链路/模式对比整理的追问见
[docs/答辩追问题库.md](docs/答辩追问题库.md)，现场演示脚本见
[docs/答辩演示与设计模式讲解.md](docs/答辩演示与设计模式讲解.md)。

## 组员 B 最新交付

2026 年 12 月 23 日基于小组 `main` 提交 `f54470f` 复核 B-01 至 B-07，保留组员最新代码和答辩材料。
本轮补齐图 4 PNG、正式接口与测试矩阵，并修正 Windows 空缓存验证脚本的日志处理。

- [组员 B 交付报告](docs/组员B阶段报告.md)
- [本轮构建与演示证据](docs/evidence/b-final-20261223/README.md)
- [AOP 时序图与图源](docs/FIGURE-4.md)
