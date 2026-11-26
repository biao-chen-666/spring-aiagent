package com.menusifu.agent.springaial.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ToolDecisionRequest(
        @Size(max = 100, message = "conversationId 长度不能超过 100 个字符")
        String conversationId,

        @NotBlank(message = "message 不能为空")
        @Size(max = 4000, message = "message 长度不能超过 4000 个字符")
        String message
) {
}
