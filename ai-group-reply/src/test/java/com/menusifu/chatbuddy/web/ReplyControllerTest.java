package com.menusifu.chatbuddy.web;

import com.menusifu.chatbuddy.reply.ReplyModelClient;
import com.menusifu.chatbuddy.reply.ReplyGenerationService;
import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.reply.model.ReplyOption;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReplyController.class)
@Import({ReplyGenerationService.class, ReplyControllerTest.TestConfig.class})
class ReplyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsFourStructuredReplies() throws Exception {
        mockMvc.perform(post("/api/replies/generate")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "这个需求今天能不能完成？",
                                  "scene": "工作群",
                                  "relationship": "老板",
                                  "tone": "搞笑",
                                  "intensity": 3
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replies.length()").value(4))
                .andExpect(jsonPath("$.replies[0].stickerMood").value("tired"));
    }

    @Test
    void rejectsInvalidRequestBeforeCallingModel() throws Exception {
        mockMvc.perform(post("/api/replies/generate")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "",
                                  "scene": "工作群",
                                  "relationship": "老板",
                                  "tone": "搞笑",
                                  "intensity": 8
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.message").exists())
                .andExpect(jsonPath("$.fieldErrors.intensity").exists());
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        ReplyModelClient replyModelClient() {
            return ignored -> new ReplyGeneration(List.of(
                    new ReplyOption("幽默型", "工位已就绪，灵魂还在加载", "tired"),
                    new ReplyOption("可爱型", "先让我充五分钟电呀", "cute"),
                    new ReplyOption("调侃型", "截止时间比我跑得还快", "sarcastic"),
                    new ReplyOption("发疯型", "键盘冒烟前一定交付", "crazy")
            ));
        }
    }
}
