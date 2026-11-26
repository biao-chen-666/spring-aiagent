package com.menusifu.agent.springaial.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ToolDecisionResponse(
        String conversationId,
        boolean requiresToolExecution,
        String answer,
        List<ToolCallResponse> toolCalls
) {
}
