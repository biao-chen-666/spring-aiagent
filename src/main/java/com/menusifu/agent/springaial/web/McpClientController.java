package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.McpAgentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent/debug/1")
public class McpClientController {

    private final McpAgentService mcpAgentService;

    public McpClientController(McpAgentService mcpAgentService) {
        this.mcpAgentService = mcpAgentService;
    }

    @GetMapping("/tools")
    public ToolCatalogResponse tools() {
        List<ToolInfoResponse> tools = mcpAgentService.listTools().stream()
                .map(tool -> new ToolInfoResponse(
                        tool.name(),
                        tool.description(),
                        tool.inputSchema()
                ))
                .toList();
        return new ToolCatalogResponse(!tools.isEmpty(), tools);
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return new ChatResponse(mcpAgentService.chat(request.message()));
    }

    public record ChatRequest(
            @NotBlank(message = "message 不能为空")
            @Size(max = 4000, message = "message 长度不能超过 4000")
            String message
    ) {
    }

    public record ChatResponse(String answer) {
    }

    public record ToolCatalogResponse(
            boolean connected,
            List<ToolInfoResponse> tools
    ) {
    }

    public record ToolInfoResponse(
            String name,
            String description,
            String inputSchema
    ) {
    }
}
