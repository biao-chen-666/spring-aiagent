package com.menusifu.agent.springaial.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class AgentLoopRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentLoopRunner.class);
    private static final int MAX_LOG_CONTENT_LENGTH = 2000;

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    private final ObjectMapper objectMapper;

    public AgentLoopRunner(ChatModel chatModel,
                           ToolCallingManager toolCallingManager,
                           ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.objectMapper = objectMapper;
    }

    public AgentRunResult run(List<Message> messages,
                              List<ToolCallback> toolCallbacks,
                              AgentLoopPolicy policy) {
        String runId = UUID.randomUUID().toString();
        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(toolCallbacks)
                .internalToolExecutionEnabled(false)
                .build();

        Prompt prompt = new Prompt(messages, options);
        Instant deadline = Instant.now().plus(policy.timeout());
        Set<ToolCallKey> executedCalls = new HashSet<>();
        List<AgentRunResult.ToolCallTrace> traces = new ArrayList<>();
        int toolCallCount = 0;

        log.info("Agent 开始执行: runId={}, maxModelRounds={}, maxToolCalls={}, timeoutSeconds={}, registeredTools={}",
                runId,
                policy.maxModelRounds(),
                policy.maxToolCalls(),
                policy.timeout().toSeconds(),
                toolCallbacks.size());

        for (int round = 1; round <= policy.maxModelRounds(); round++) {
            log.info("Agent 请求模型: runId={}, modelRound={}", runId, round);
            checkDeadline(deadline);
            ChatResponse response = chatModel.call(prompt);
            checkDeadline(deadline);

            if (!response.hasToolCalls()) {
                String answer = response.getResult().getOutput().getText();
                log.info("Agent 执行完成: runId={}, modelRounds={}, toolCalls={}, answer={}",
                        runId,
                        round,
                        toolCallCount,
                        compactForLog(answer));
                return new AgentRunResult(
                        answer,
                        round,
                        toolCallCount,
                        List.copyOf(traces)
                );
            }

            var requestedCalls = response.getResult().getOutput().getToolCalls();
            log.info("模型返回工具调用: runId={}, modelRound={}, requestedToolCalls={}",
                    runId,
                    round,
                    requestedCalls.size());
            toolCallCount += requestedCalls.size();
            if (toolCallCount > policy.maxToolCalls()) {
                log.warn("Agent 工具调用次数超限: runId={}, modelRound={}, toolCalls={}, maxToolCalls={}",
                        runId,
                        round,
                        toolCallCount,
                        policy.maxToolCalls());
                throw new AgentExecutionException("Agent 超过最大工具调用次数");
            }

            Map<String, JsonNode> argumentsByCallId = new HashMap<>();
            for (var requestedCall : requestedCalls) {
                JsonNode arguments = parseJson(
                        requestedCall.arguments(),
                        "模型返回了无法解析的工具参数"
                );
                log.info("模型建议调用工具: runId={}, modelRound={}, toolName={}, arguments={}",
                        runId,
                        round,
                        requestedCall.name(),
                        compactForLog(arguments.toString()));
                ToolCallKey callKey = new ToolCallKey(requestedCall.name(), arguments);
                if (!executedCalls.add(callKey)) {
                    log.warn("Agent 检测到重复工具调用: runId={}, modelRound={}, toolName={}, arguments={}",
                            runId,
                            round,
                            requestedCall.name(),
                            compactForLog(arguments.toString()));
                    throw new AgentExecutionException(
                            "Agent 重复调用相同工具和参数：" + requestedCall.name()
                    );
                }
                argumentsByCallId.put(requestedCall.id(), arguments);
            }

            int previousMessageCount = prompt.getInstructions().size();
            log.info("Agent 开始执行工具: runId={}, modelRound={}, toolCount={}",
                    runId,
                    round,
                    requestedCalls.size());
            ToolExecutionResult executionResult =
                    toolCallingManager.executeToolCalls(prompt, response);
            checkDeadline(deadline);

            List<Message> updatedHistory = executionResult.conversationHistory();
            Map<String, ToolResponseMessage.ToolResponse> responsesByCallId =
                    collectNewToolResponses(updatedHistory, previousMessageCount);

            for (var requestedCall : requestedCalls) {
                ToolResponseMessage.ToolResponse toolResponse =
                        responsesByCallId.get(requestedCall.id());
                JsonNode result = toolResponse == null
                        ? objectMapper.nullNode()
                        : parseJsonOrText(toolResponse.responseData());

                log.info("工具执行完成: runId={}, modelRound={}, toolName={}, result={}",
                        runId,
                        round,
                        requestedCall.name(),
                        compactForLog(result.toString()));

                traces.add(new AgentRunResult.ToolCallTrace(
                        round,
                        requestedCall.name(),
                        argumentsByCallId.get(requestedCall.id()),
                        result
                ));
            }

            if (executionResult.returnDirect()) {
                String directResult = traces.isEmpty()
                        ? null
                        : traces.getLast().result().toString();
                log.info("工具要求直接返回，Agent 停止调用模型: runId={}, modelRounds={}, toolCalls={}, result={}",
                        runId,
                        round,
                        toolCallCount,
                        compactForLog(directResult));
                return new AgentRunResult(
                        directResult,
                        round,
                        toolCallCount,
                        List.copyOf(traces)
                );
            }

            log.info("工具结果已加入会话，准备下一轮模型请求: runId={}, completedModelRound={}, totalToolCalls={}",
                    runId,
                    round,
                    toolCallCount);
            prompt = new Prompt(updatedHistory, options);
        }

        log.warn("Agent 模型调用轮数超限: runId={}, maxModelRounds={}, toolCalls={}",
                runId,
                policy.maxModelRounds(),
                toolCallCount);
        throw new AgentExecutionException("Agent 超过最大模型调用轮数");
    }

    private Map<String, ToolResponseMessage.ToolResponse> collectNewToolResponses(
            List<Message> history,
            int previousMessageCount) {
        Map<String, ToolResponseMessage.ToolResponse> responses = new HashMap<>();
        for (int index = previousMessageCount; index < history.size(); index++) {
            if (history.get(index) instanceof ToolResponseMessage toolResponseMessage) {
                for (var response : toolResponseMessage.getResponses()) {
                    responses.put(response.id(), response);
                }
            }
        }
        return responses;
    }

    private JsonNode parseJsonOrText(String value) {
        if (value == null) {
            return objectMapper.nullNode();
        }
        try {
            return objectMapper.readTree(value);
        }
        catch (JsonProcessingException exception) {
            return objectMapper.getNodeFactory().textNode(value);
        }
    }

    private JsonNode parseJson(String value, String errorMessage) {
        try {
            return objectMapper.readTree(value);
        }
        catch (JsonProcessingException exception) {
            throw new AgentExecutionException(errorMessage, exception);
        }
    }

    private void checkDeadline(Instant deadline) {
        if (Instant.now().isAfter(deadline)) {
            throw new AgentExecutionException("Agent 执行超时");
        }
    }

    private String compactForLog(String content) {
        if (content == null) {
            return "null";
        }
        String compact = content.replaceAll("\\s+", " ").trim();
        if (compact.length() <= MAX_LOG_CONTENT_LENGTH) {
            return compact;
        }
        return compact.substring(0, MAX_LOG_CONTENT_LENGTH) + "...";
    }

    private record ToolCallKey(String toolName, JsonNode arguments) {
    }
}
