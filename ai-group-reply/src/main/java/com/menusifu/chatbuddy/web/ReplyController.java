package com.menusifu.chatbuddy.web;

import com.menusifu.chatbuddy.reply.ReplyGenerationService;
import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.web.dto.ReplyRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/replies")
public class ReplyController {

    private final ReplyGenerationService replyGenerationService;

    public ReplyController(ReplyGenerationService replyGenerationService) {
        this.replyGenerationService = replyGenerationService;
    }

    @PostMapping("/generate")
    public ReplyGeneration generate(@Valid @RequestBody ReplyRequest request) {
        return replyGenerationService.generate(request);
    }
}
