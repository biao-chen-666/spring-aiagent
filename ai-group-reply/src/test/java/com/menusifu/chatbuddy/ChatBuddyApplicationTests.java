package com.menusifu.chatbuddy;

import com.menusifu.chatbuddy.reply.ReplyModelClient;
import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.reply.model.ReplyOption;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.List;

@SpringBootTest(properties = {
        "chatbuddy.ai.enabled=false",
        "spring.ai.model.chat=none"
})
@Import(ChatBuddyApplicationTests.TestConfig.class)
class ChatBuddyApplicationTests {

    @Test
    void contextLoads() {
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        ReplyModelClient replyModelClient() {
            return ignored -> new ReplyGeneration(List.of(
                    new ReplyOption("幽默型", "测试回复一", "tired"),
                    new ReplyOption("可爱型", "测试回复二", "cute"),
                    new ReplyOption("调侃型", "测试回复三", "sarcastic"),
                    new ReplyOption("发疯型", "测试回复四", "crazy")
            ));
        }
    }
}
