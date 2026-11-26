package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.ToolDecisionService;
import com.menusifu.agent.springaial.web.dto.ToolCallResponse;
import com.menusifu.agent.springaial.web.dto.ToolDecisionRequest;
import com.menusifu.agent.springaial.web.dto.ToolDecisionResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent/debug")
@Profile("!prod")
public class ToolDecisionController {

    private static final Logger log = LoggerFactory.getLogger(ToolDecisionController.class);

    private final ToolDecisionService toolDecisionService;

    public ToolDecisionController(ToolDecisionService toolDecisionService) {
        this.toolDecisionService = toolDecisionService;
    }

    @PostMapping("/tool-decision")
    public ToolDecisionResponse decide(
            @Valid @RequestBody ToolDecisionRequest request) {
        ToolDecisionService.ToolDecision decision =
                toolDecisionService.decide(request.conversationId(), request.message());
        printChatMemory(decision.conversationId());

        return new ToolDecisionResponse(
                decision.conversationId(),
                decision.requiresToolExecution(),
                decision.directAnswer(),
                decision.toolCalls().stream()
                        .map(call -> new ToolCallResponse(
                                call.id(),
                                call.name(),
                                call.arguments()
                        ))
                        .toList()
        );
    }

    private void printChatMemory(String conversationId) {
        ToolDecisionService.ChatMemorySnapshot snapshot =
                toolDecisionService.getChatMemory(conversationId);

        log.info("ToolDecision Chat Memory: conversationId={}, memoryKey={}, messages={}",
                conversationId,
                snapshot.memoryConversationId(),
                snapshot.messages().size());

        for (int index = 0; index < snapshot.messages().size(); index++) {
            var message = snapshot.messages().get(index);
            log.info("ToolDecision Chat Memory[{}]: role={}, content={}",
                    index + 1,
                    message.getMessageType(),
                    message.getText());
        }
    }
}
