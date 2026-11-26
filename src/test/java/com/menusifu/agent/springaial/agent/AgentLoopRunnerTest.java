package com.menusifu.agent.springaial.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgentLoopRunnerTest {

    private final ChatModel chatModel = mock(ChatModel.class);
    private final ToolCallingManager toolCallingManager = mock(ToolCallingManager.class);
    private final AgentLoopRunner runner = new AgentLoopRunner(
            chatModel,
            toolCallingManager,
            new ObjectMapper()
    );

    @Test
    void shouldExecuteToolAndContinueModelLoop() {
        ChatResponse toolCallResponse = toolCallResponse(
                "call-1",
                "queryPrintTask",
                "{\"orderId\":80002}"
        );
        ChatResponse finalResponse = textResponse("打印失败，原因是打印机离线");
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(toolCallResponse, finalResponse);

        ToolResponseMessage toolResponseMessage = ToolResponseMessage.builder()
                .responses(List.of(new ToolResponseMessage.ToolResponse(
                        "call-1",
                        "queryPrintTask",
                        "{\"found\":true,\"code\":\"PRINT_FAILED\"}"
                )))
                .build();
        when(toolCallingManager.executeToolCalls(any(Prompt.class), any(ChatResponse.class)))
                .thenReturn(ToolExecutionResult.builder()
                        .conversationHistory(List.of(
                                new UserMessage("订单 80002 为什么没有打印"),
                                toolCallResponse.getResult().getOutput(),
                                toolResponseMessage
                        ))
                        .build());

        AgentRunResult result = runner.run(
                List.<Message>of(new UserMessage("订单 80002 为什么没有打印")),
                List.of(),
                new AgentLoopPolicy(3, 3, Duration.ofSeconds(5))
        );

        assertThat(result.answer()).isEqualTo("打印失败，原因是打印机离线");
        assertThat(result.modelRounds()).isEqualTo(2);
        assertThat(result.toolCallCount()).isEqualTo(1);
        assertThat(result.toolCalls()).hasSize(1);
        assertThat(result.toolCalls().getFirst().toolName()).isEqualTo("queryPrintTask");
        assertThat(result.toolCalls().getFirst().result().get("code").asText())
                .isEqualTo("PRINT_FAILED");
    }

    @Test
    void shouldStopRepeatedToolCallWithSameArguments() {
        ChatResponse repeatedCall = toolCallResponse(
                "call-1",
                "queryPrintTask",
                "{\"orderId\":80002}"
        );
        ChatResponse repeatedCallWithNewId = toolCallResponse(
                "call-2",
                "queryPrintTask",
                "{\"orderId\":80002}"
        );
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(repeatedCall, repeatedCallWithNewId);
        when(toolCallingManager.executeToolCalls(any(Prompt.class), any(ChatResponse.class)))
                .thenReturn(ToolExecutionResult.builder()
                        .conversationHistory(List.of(
                                new UserMessage("订单 80002 为什么没有打印"),
                                repeatedCall.getResult().getOutput(),
                                ToolResponseMessage.builder()
                                        .responses(List.of(new ToolResponseMessage.ToolResponse(
                                                "call-1",
                                                "queryPrintTask",
                                                "{\"found\":false}"
                                        )))
                                        .build()
                        ))
                        .build());

        assertThatThrownBy(() -> runner.run(
                List.<Message>of(new UserMessage("订单 80002 为什么没有打印")),
                List.of(),
                new AgentLoopPolicy(3, 3, Duration.ofSeconds(5))
        ))
                .isInstanceOf(AgentExecutionException.class)
                .hasMessageContaining("重复调用相同工具");
    }

    private ChatResponse toolCallResponse(String id, String name, String arguments) {
        AssistantMessage message = AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall(
                        id,
                        "function",
                        name,
                        arguments
                )))
                .build();
        return new ChatResponse(List.of(new Generation(message)));
    }

    private ChatResponse textResponse(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
