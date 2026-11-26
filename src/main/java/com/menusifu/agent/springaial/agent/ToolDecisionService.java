package com.menusifu.agent.springaial.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menusifu.agent.springaial.security.TenantContext;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 学习用途：关闭自动工具执行，只暴露模型第一次返回的 Tool Call 决策。
 */
@Service
@Profile("!prod")
public class ToolDecisionService {

    private final ChatModel chatModel;
    private final OrderTools orderTools;
    private final ObjectMapper objectMapper;
    private final ChatMemory chatMemory;
    private final TenantContext tenantContext;

    public ToolDecisionService(ChatModel chatModel,
                               OrderTools orderTools,
                               ObjectMapper objectMapper,
                               ChatMemory chatMemory,
                               TenantContext tenantContext) {
        this.chatModel = chatModel;
        this.orderTools = orderTools;
        this.objectMapper = objectMapper;
        this.chatMemory = chatMemory;
        this.tenantContext = tenantContext;
    }

    public ToolDecision decide(String conversationId, String message) {
        String resolvedConversationId = resolveConversationId(conversationId);
        ToolCallback[] callbacks = ToolCallbacks.from(orderTools);
        String memoryConversationId = buildMemoryConversationId(resolvedConversationId);

        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(callbacks)
                .internalToolExecutionEnabled(false)
                .build();

        UserMessage currentUserMessage = new UserMessage(message);
        List<Message> promptMessages = new ArrayList<>();
        promptMessages.add(new SystemMessage("""
                你是订单查询助手。
                涉及具体订单事实时，必须使用工具，不能猜测订单数据。
                """));
        promptMessages.addAll(chatMemory.get(memoryConversationId));
        promptMessages.add(currentUserMessage);

        Prompt prompt = new Prompt(promptMessages, options);

        ChatResponse response = chatModel.call(prompt);
        AssistantMessage output = response.getResult().getOutput();

        List<ToolCallDecision> toolCalls = output.getToolCalls().stream()
                .map(call -> new ToolCallDecision(
                        call.id(),
                        call.name(),
                        parseArguments(call.arguments())
                ))
                .toList();

        chatMemory.add(memoryConversationId, currentUserMessage);
        chatMemory.add(memoryConversationId,
                response.hasToolCalls()
                        ? buildToolDecisionSummary(toolCalls)
                        : output);

        return new ToolDecision(
                resolvedConversationId,
                response.hasToolCalls(),
                response.hasToolCalls() ? null : output.getText(),
                toolCalls
        );
    }

    public ChatMemorySnapshot getChatMemory(String conversationId) {
        String memoryConversationId = buildMemoryConversationId(conversationId);
        return new ChatMemorySnapshot(
                memoryConversationId,
                List.copyOf(chatMemory.get(memoryConversationId))
        );
    }

    private String resolveConversationId(String conversationId) {
        return StringUtils.hasText(conversationId)
                ? conversationId.trim()
                : UUID.randomUUID().toString();
    }

    private String buildMemoryConversationId(String conversationId) {
        return tenantContext.getCurrentMerchantId()
                + ":tool-decision:"
                + conversationId;
    }

    private AssistantMessage buildToolDecisionSummary(List<ToolCallDecision> toolCalls) {
        String calls = toolCalls.stream()
                .map(call -> call.name() + "(" + call.arguments() + ")")
                .collect(Collectors.joining(", "));

        return AssistantMessage.builder()
                .content("调试模式：模型建议调用工具 " + calls + "，但工具未执行。")
                .build();
    }

    private JsonNode parseArguments(String arguments) {
        try {
            return objectMapper.readTree(arguments);
        }
        catch (JsonProcessingException exception) {
            throw new IllegalStateException("模型返回了无法解析的工具参数", exception);
        }
    }

    public record ToolDecision(
            String conversationId,
            boolean requiresToolExecution,
            String directAnswer,
            List<ToolCallDecision> toolCalls
    ) {
    }

    public record ToolCallDecision(
            String id,
            String name,
            JsonNode arguments
    ) {
    }

    public record ChatMemorySnapshot(
            String memoryConversationId,
            List<Message> messages
    ) {
    }
}
