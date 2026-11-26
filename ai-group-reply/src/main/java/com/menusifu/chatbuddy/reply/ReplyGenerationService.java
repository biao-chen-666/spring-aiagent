package com.menusifu.chatbuddy.reply;

import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.reply.model.ReplyOption;
import com.menusifu.chatbuddy.web.dto.ReplyRequest;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
public class ReplyGenerationService {

    private static final Set<String> ALLOWED_MOODS = Set.of(
            "cute", "tired", "angry", "sarcastic", "crazy"
    );

    private final ReplyModelClient modelClient;

    public ReplyGenerationService(ReplyModelClient modelClient) {
        this.modelClient = modelClient;
    }

    public ReplyGeneration generate(ReplyRequest request) {
        ReplyGeneration generation = modelClient.generate(request);
        validate(generation);
        return generation;
    }

    private void validate(ReplyGeneration generation) {
        if (generation == null || generation.replies() == null || generation.replies().size() != 4) {
            throw new InvalidModelResponseException("模型没有返回4条回复");
        }

        Set<String> uniqueTexts = new HashSet<>();
        for (ReplyOption option : generation.replies()) {
            if (option == null || isBlank(option.style()) || isBlank(option.text())) {
                throw new InvalidModelResponseException("模型返回了不完整的回复");
            }
            if (!ALLOWED_MOODS.contains(option.stickerMood())) {
                throw new InvalidModelResponseException("模型返回了不支持的表情情绪");
            }
            if (!uniqueTexts.add(option.text().strip())) {
                throw new InvalidModelResponseException("模型返回了重复的回复");
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
