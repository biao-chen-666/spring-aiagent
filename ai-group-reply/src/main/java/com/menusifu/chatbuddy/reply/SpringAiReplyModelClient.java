package com.menusifu.chatbuddy.reply;

import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.web.dto.ReplyRequest;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "chatbuddy.ai.enabled", havingValue = "true", matchIfMissing = true)
public class SpringAiReplyModelClient implements ReplyModelClient {

    private final ChatClient chatClient;
    private final ReplyPromptService promptService;

    public SpringAiReplyModelClient(ChatClient.Builder chatClientBuilder,
                                    ReplyPromptService promptService) {
        this.chatClient = chatClientBuilder.build();
        this.promptService = promptService;
    }

    @Override
    public ReplyGeneration generate(ReplyRequest request) {
        try {
            return chatClient.prompt()
                    .system(promptService.systemPrompt())
                    .user(promptService.userPrompt(request))
                    .call()
                    .entity(ReplyGeneration.class);
        }
        catch (RuntimeException exception) {
            throw new ReplyModelException("调用或解析模型响应失败", exception);
        }
    }
}
