package com.menusifu.agent.springaial.agent;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record AgentRunResult(
        String answer,
        int modelRounds,
        int toolCallCount,
        List<ToolCallTrace> toolCalls
) {

    public record ToolCallTrace(
            int modelRound,
            String toolName,
            JsonNode arguments,
            JsonNode result
    ) {
    }
}
