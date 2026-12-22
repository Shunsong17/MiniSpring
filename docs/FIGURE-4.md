# 图 4 AOP 与业务调用时序

本图对应正式整合工程。容器创建目标、注入依赖并初始化后，经 JdkProxyBeanEnhancer 创建接口代理。singleton 缓存该最终对外代理，其他 Bean 按业务接口注入也得到代理。

![图 4 AOP 正常与异常调用时序](figures/figure4-aop-sequence.png)

可直接将 PNG 插入最终 DOCX。Python 图源为 [make_figure4.py](figures/make_figure4.py)，运行 `python docs/figures/make_figure4.py` 重建，依赖 Pillow 和 Windows 自带中文字体。下方 Mermaid 保留可编辑时序。

```mermaid
sequenceDiagram
    autonumber
    participant C as 调用方
    participant P as JDK 接口代理
    participant I as MethodInvocation
    participant L as LogInterceptor
    participant T as TimerInterceptor
    participant B as 真实业务目标
    Note over P,B: 容器已完成目标初始化并缓存对外代理
    C->>P: LibraryOperations.borrow(request)
    P->>I: 为本次调用新建上下文
    I->>L: invoke
    Note right of L: log-enter
    L->>I: proceed
    I->>T: invoke
    Note right of T: timer-start 与 nanoTime
    T->>I: proceed
    I->>B: 反射执行实现方法一次
    alt 正常完成
        B-->>I: BorrowRecord
        I-->>T: 返回结果
        Note right of T: finally 记录 timer-end 和耗时
        T-->>L: 返回结果
        Note right of L: finally 记录 log-exit
        L-->>P: 返回结果
        P-->>C: 同一个业务结果
    else 运行时异常
        B-->>I: InvocationTargetException
        Note right of I: 解包为原始 cause
        I-->>T: 原业务异常
        Note right of T: finally 仍记录 timer-end 和耗时
        T-->>L: 原业务异常
        Note right of L: finally 仍记录 log-exit
        L-->>P: 原业务异常
        P-->>C: 原业务异常对象
    end
```

## 图的阅读要点

- 日志在外层，计时在内层，进入与退出按嵌套关系组织。计时排除外层日志开销，仍含区间内反射和推进成本。
- 完整测试轨迹是 log-enter → timer-start → target → timer-end → log-exit，target 由测试业务探针记录，生产拦截器只记录其余四项。
- 每次调用创建新上下文，目标最多一次。异常时两个 finally 都执行，测试以 assertSame 比较原运行时异常对象。
- 未标记方法走空链，this 自调用留在目标内部，Object 方法采用代理身份语义，均不进入监控拦截器。
- 图聚焦业务接口调用，获取代理之前的 getBean 统计由 MetricsBeanFactory 负责，业务方法本身不增加获取计数。
- 正常轨迹由 T09 验证，异常由 T10 验证，代理注入与目标销毁由 ContainerAopMetricsIntegrationTest 验证。
