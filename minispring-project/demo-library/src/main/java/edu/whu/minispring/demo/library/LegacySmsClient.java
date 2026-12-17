package edu.whu.minispring.demo.library;

import java.util.ArrayList;
import java.util.List;

/** 任务书给出的第三方模拟组件。公开接口仅提供默认构造和 pushText。 */
public final class LegacySmsClient {
    record Call(String phone, String text) {}

    private final List<Call> calls = new ArrayList<>();
    private final boolean gatewayResult;

    public LegacySmsClient() {
        this(true);
    }

    // 模拟网关的包内配置，供测试复现拒收。适配器无须知道该配置。
    LegacySmsClient(boolean gatewayResult) {
        this.gatewayResult = gatewayResult;
    }

    public boolean pushText(String phone, String text) {
        calls.add(new Call(phone, text));
        return gatewayResult;
    }

    List<Call> calls() {
        return List.copyOf(calls);
    }
}

