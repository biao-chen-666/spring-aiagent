package com.menusifu.agent.springaial.agent;

import java.time.Duration;

public record AgentLoopPolicy(
        int maxModelRounds,
        int maxToolCalls,
        Duration timeout
) {

    public AgentLoopPolicy {
        if (maxModelRounds <= 0 || maxToolCalls <= 0) {
            throw new IllegalArgumentException("Agent 调用上限必须大于 0");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("Agent 超时时间必须大于 0");
        }
    }

    public static AgentLoopPolicy diagnosticDefaults() {
        return new AgentLoopPolicy(5, 8, Duration.ofSeconds(15));
    }
}
