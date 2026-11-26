package com.menusifu.agent.springaial.agent;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * mcp-server Profile 下将现有本地 OrderTools 发布为远程 MCP Tool。
 */
@Configuration(proxyBeanMethods = false)
@Profile("mcp-server")
public class McpServerConfiguration {

    @Bean
    ToolCallbackProvider mcpOrderToolProvider(OrderTools orderTools) {
        return ToolCallbackProvider.from(ToolCallbacks.from(orderTools));
    }
}
