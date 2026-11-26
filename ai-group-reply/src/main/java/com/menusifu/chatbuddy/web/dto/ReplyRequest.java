package com.menusifu.chatbuddy.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReplyRequest(
        @NotBlank(message = "聊天内容不能为空")
        @Size(max = 500, message = "聊天内容不能超过500个字符")
        String message,

        @NotBlank(message = "聊天场景不能为空")
        @Size(max = 30, message = "聊天场景不能超过30个字符")
        String scene,

        @NotBlank(message = "对方关系不能为空")
        @Size(max = 30, message = "对方关系不能超过30个字符")
        String relationship,

        @NotBlank(message = "回复风格不能为空")
        @Size(max = 20, message = "回复风格不能超过20个字符")
        String tone,

        @NotNull(message = "幽默程度不能为空")
        @Min(value = 1, message = "幽默程度不能小于1")
        @Max(value = 5, message = "幽默程度不能大于5")
        Integer intensity
) {
}
