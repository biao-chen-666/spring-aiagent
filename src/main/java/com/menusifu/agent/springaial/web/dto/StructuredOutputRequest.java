package com.menusifu.agent.springaial.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StructuredOutputRequest(
        @NotBlank(message = "message 不能为空")
        @Size(max = 4000, message = "message 长度不能超过 4000 个字符")
        String message
) {
}
