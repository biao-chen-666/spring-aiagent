package com.menusifu.chatbuddy.reply;

import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.reply.model.ReplyOption;
import com.menusifu.chatbuddy.web.dto.ReplyRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReplyGenerationServiceTest {

    private final ReplyRequest request = new ReplyRequest(
            "这个需求今天能不能完成？", "工作群", "老板", "搞笑", 3
    );

    @Test
    void returnsValidModelResult() {
        ReplyGeneration modelResult = generation(
                option("幽默型", "工位已就绪，灵魂还在加载", "tired"),
                option("可爱型", "先让我充五分钟电呀", "cute"),
                option("调侃型", "截止时间比我跑得还快", "sarcastic"),
                option("发疯型", "键盘冒烟前一定交付", "crazy")
        );
        ReplyGenerationService service = new ReplyGenerationService(ignored -> modelResult);

        ReplyGeneration result = service.generate(request);

        assertThat(result.replies()).hasSize(4);
    }

    @Test
    void rejectsResultWhenModelDoesNotReturnFourReplies() {
        ReplyGeneration modelResult = new ReplyGeneration(List.of(
                option("幽默型", "正在努力加载", "tired")
        ));
        ReplyGenerationService service = new ReplyGenerationService(ignored -> modelResult);

        assertThatThrownBy(() -> service.generate(request))
                .isInstanceOf(InvalidModelResponseException.class)
                .hasMessageContaining("4条");
    }

    @Test
    void rejectsDuplicateReplies() {
        ReplyGeneration modelResult = generation(
                option("幽默型", "马上安排", "tired"),
                option("可爱型", "马上安排", "cute"),
                option("调侃型", "时间非常有想法", "sarcastic"),
                option("发疯型", "键盘已经开始冒烟", "crazy")
        );
        ReplyGenerationService service = new ReplyGenerationService(ignored -> modelResult);

        assertThatThrownBy(() -> service.generate(request))
                .isInstanceOf(InvalidModelResponseException.class)
                .hasMessageContaining("重复");
    }

    private ReplyGeneration generation(ReplyOption... options) {
        return new ReplyGeneration(List.of(options));
    }

    private ReplyOption option(String style, String text, String mood) {
        return new ReplyOption(style, text, mood);
    }
}
