# 图 4 AOP 与业务调用时序

图中从调用方到真实业务的链路已经用手动装配测试验证。目标初始化、缓存和容器注入由 A 后续接入。`target` 为测试探针记录的业务执行标记，其他四项由正式拦截器记录。

```mermaid
sequenceDiagram
    autonumber
    participant Caller as 调用方
    participant Proxy as JDK 接口代理
    participant Call as MethodInvocation
    participant Log as LogInterceptor
    participant Timer as TimerInterceptor
    participant Target as 真实业务目标
    Note over Proxy,Target: 实现方法上的 Monitored 决定是否增强
    Caller->>Proxy: LibraryOperations.borrow(request)
    Proxy->>Call: 为本次调用创建上下文
    Call->>Log: invoke
    Note right of Log: log-enter
    Log->>Call: proceed
    Call->>Timer: invoke
    Note right of Timer: timer-start 与 nanoTime
    Timer->>Call: proceed
    Call->>Target: 反射调用实现方法 一次
    alt 正常完成
        Target-->>Call: BorrowRecord
        Call-->>Timer: 结果
        Note right of Timer: finally 记录 timer-end 和耗时
        Timer-->>Log: 结果
        Note right of Log: finally 记录 log-exit
        Log-->>Proxy: 结果
        Proxy-->>Caller: 同一个业务结果
    else 运行时异常
        Target-->>Call: 原业务异常
        Note right of Call: 解包 InvocationTargetException
        Call-->>Timer: 原异常对象
        Note right of Timer: finally 仍记录 timer-end 和耗时
        Timer-->>Log: 原异常对象
        Note right of Log: finally 仍记录 log-exit
        Log-->>Proxy: 原异常对象
        Proxy-->>Caller: 原异常对象
    end
```

未标记方法直接通过空拦截器列表调用目标。`this.otherMethod()` 留在原始对象内部，不进入代理。Object 方法使用代理身份语义，不进入业务拦截器。
