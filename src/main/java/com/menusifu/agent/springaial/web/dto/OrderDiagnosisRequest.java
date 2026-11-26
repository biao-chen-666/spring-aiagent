package com.menusifu.agent.springaial.web.dto;

import com.menusifu.agent.springaial.print.PrintSimulationScenario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderDiagnosisRequest(
        @NotBlank(message = "message 不能为空")
        @Size(max = 4000, message = "message 长度不能超过 4000 个字符")
        String message,

        PrintSimulationScenario scenario
) {
}
