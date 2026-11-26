package com.menusifu.agent.springaial.agent;

import com.menusifu.agent.springaial.security.TenantContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderAgentService {

    private static final Logger log = LoggerFactory.getLogger(OrderAgentService.class);

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final TenantContext tenantContext;

    public OrderAgentService(ChatClient chatClient,
                             ChatMemory chatMemory,
                             TenantContext tenantContext) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.tenantContext = tenantContext;
    }

    public String chat(String conversationId, String message) {
        String memoryConversationId = buildMemoryConversationId(conversationId);
        logModelRequest(memoryConversationId, message);

        String answer = chatClient.prompt()
                .user(message)
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        memoryConversationId
                ))
                .call()
                .content();

        logStoredMemory(memoryConversationId);
        return answer;
    }

    private String buildMemoryConversationId(String conversationId) {
        return tenantContext.getCurrentMerchantId() + ":" + conversationId;
    }

    private void logModelRequest(String conversationId, String currentMessage) {
        var history = chatMemory.get(conversationId);

        log.info("发送模型请求: conversationId={}, historyMessages={}", conversationId, history.size());
        for (int index = 0; index < history.size(); index++) {
            Message historyMessage = history.get(index);
            log.info("历史消息[{}]: role={}, content={}",
                    index + 1,
                    historyMessage.getMessageType(),
                    historyMessage.getText());
        }
        log.info("当前用户消息: {}", currentMessage);
    }

    private void logStoredMemory(String conversationId) {
        var history = chatMemory.get(conversationId);

        log.info("模型返回后的 Chat Memory: conversationId={}, messages={}",
                conversationId,
                history.size());
        for (int index = 0; index < history.size(); index++) {
            Message historyMessage = history.get(index);
            log.info("已保存消息[{}]: role={}, content={}",
                    index + 1,
                    historyMessage.getMessageType(),
                    historyMessage.getText());
        }
    }
}
