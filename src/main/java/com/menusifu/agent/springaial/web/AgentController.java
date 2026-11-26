package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.OrderAgentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final OrderAgentService agentService;

    public AgentController(OrderAgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return new ChatResponse(agentService.chat(request.conversationId(), request.message()));
    }

    public record ChatRequest(
            @NotBlank(message = "conversationId 不能为空")
            @Size(max = 100, message = "conversationId 长度不能超过 100")
            String conversationId,

            @NotBlank(message = "message 不能为空")
            @Size(max = 4000, message = "message 长度不能超过 4000")
            String message
    ) {
    }

    public record ChatResponse(String answer) {
    }
}
