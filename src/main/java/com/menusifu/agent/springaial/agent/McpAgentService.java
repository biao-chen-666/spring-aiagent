package com.menusifu.agent.springaial.agent;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 独立的 MCP 学习入口，只注册远程 MCP Tool，避免与现有本地 queryOrder 重名。
 */
@Service
public class McpAgentService {

    private static final Logger log = LoggerFactory.getLogger(McpAgentService.class);
    private static final int MAX_MODEL_ROUNDS = 5;
    private static final String SYSTEM_PROMPT = """
            你是 MCP Tool 调用测试助手。
            用户要求查询外部数据时，必须优先使用已注册的 MCP Tool。
            只能根据工具返回结果回答，不得编造数据。
            使用中文简洁回答。
            """;

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    /** 只接收 MCP Client 创建的远程 Tool Provider，不接收本地 ToolCallbackProvider。 */
    private final ObjectProvider<SyncMcpToolCallbackProvider> mcpToolCallbackProviders;

    public McpAgentService(ChatModel chatModel,
                           ToolCallingManager toolCallingManager,
                           ObjectProvider<SyncMcpToolCallbackProvider> mcpToolCallbackProviders) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.mcpToolCallbackProviders = mcpToolCallbackProviders;
    }

    public List<McpToolInfo> listTools() {
        return Arrays.stream(getToolCallbacks())
                .map(ToolCallback::getToolDefinition)
                .map(definition -> new McpToolInfo(
                        definition.name(),
                        definition.description(),
                        definition.inputSchema()
                ))
                .toList();
    }

    public String chat(String message) {
        String runId = UUID.randomUUID().toString();
        ToolCallback[] toolCallbacks = Arrays.stream(getToolCallbacks())
                .map(toolCallback -> loggingToolCallback(runId, toolCallback))
                .toArray(ToolCallback[]::new);
        if (toolCallbacks.length == 0) {
            throw new McpClientUnavailableException(
                    "没有发现 MCP 工具，请检查 MCP Client 是否启用以及 Server 地址是否正确"
            );
        }

        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(toolCallbacks)
                .internalToolExecutionEnabled(false)
                .build();
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM_PROMPT));
        messages.add(new UserMessage(message));
        Prompt prompt = new Prompt(messages, options);

        log.info("MCP Agent 开始执行: runId={}, registeredTools={}", runId,
                Arrays.stream(toolCallbacks)
                        .map(callback -> callback.getToolDefinition().name())
                        .toList());

        for (int round = 1; round <= MAX_MODEL_ROUNDS; round++) {
            logModelRequest(runId, round, prompt, toolCallbacks);
            ChatResponse response = chatModel.call(prompt);
            logModelResponse(runId, round, response);

            if (response == null || response.getResult() == null) {
                throw new IllegalStateException("模型未返回有效结果");
            }
            if (!response.hasToolCalls()) {
                String answer = response.getResult().getOutput().getText();
                log.info("MCP Agent 执行完成: runId={}, modelRounds={}, answer={}",
                        runId, round, answer);
                return answer;
            }

            ToolExecutionResult executionResult =
                    toolCallingManager.executeToolCalls(prompt, response);
            log.info("MCP Agent Tool 结果已写入会话: runId={}, modelRound={}, returnDirect={}",
                    runId, round, executionResult.returnDirect());
            logConversationHistory(runId, round, executionResult.conversationHistory());

            if (executionResult.returnDirect()) {
                Message lastMessage = executionResult.conversationHistory().getLast();
                return lastMessage.getText();
            }
            prompt = new Prompt(executionResult.conversationHistory(), options);
        }

        throw new IllegalStateException("MCP Agent 超过最大模型调用轮数：" + MAX_MODEL_ROUNDS);
    }

    private void logModelRequest(String runId,
                                 int round,
                                 Prompt prompt,
                                 ToolCallback[] toolCallbacks) {
        log.info("========== MCP 模型请求开始: runId={}, modelRound={} ==========", runId, round);
        for (int index = 0; index < prompt.getInstructions().size(); index++) {
            Message message = prompt.getInstructions().get(index);
            log.info("模型请求消息[{}]: role={}, message={}",
                    index + 1, message.getMessageType(), message);
        }
        for (int index = 0; index < toolCallbacks.length; index++) {
            ToolDefinition definition = toolCallbacks[index].getToolDefinition();
            log.info("模型可用工具[{}]: name={}, description={}, inputSchema={}",
                    index + 1, definition.name(), definition.description(), definition.inputSchema());
        }
        log.info("模型请求选项: internalToolExecutionEnabled={}",
                ToolCallingChatOptions.isInternalToolExecutionEnabled(prompt.getOptions()));
        log.info("========== MCP 模型请求结束: runId={}, modelRound={} ==========", runId, round);
    }

    private void logModelResponse(String runId, int round, ChatResponse response) {
        log.info("========== MCP 模型响应开始: runId={}, modelRound={} ==========", runId, round);
        if (response == null) {
            log.info("模型原始响应: null");
        }
        else {
            log.info("模型响应元数据: {}", response.getMetadata());
            for (int index = 0; index < response.getResults().size(); index++) {
                var generation = response.getResults().get(index);
                var output = generation.getOutput();
                log.info("模型响应结果[{}]: text={}, metadata={}, messageMetadata={}",
                        index + 1, output.getText(), generation.getMetadata(), output.getMetadata());
                for (int toolIndex = 0; toolIndex < output.getToolCalls().size(); toolIndex++) {
                    var toolCall = output.getToolCalls().get(toolIndex);
                    log.info("模型响应 ToolCall[{}]: id={}, type={}, name={}, arguments={}",
                            toolIndex + 1,
                            toolCall.id(),
                            toolCall.type(),
                            toolCall.name(),
                            toolCall.arguments());
                }
            }
            log.info("模型原始 ChatResponse: {}", response);
        }
        log.info("========== MCP 模型响应结束: runId={}, modelRound={} ==========", runId, round);
    }

    private void logConversationHistory(String runId, int round, List<Message> messages) {
        log.info("========== MCP Tool 执行后完整会话: runId={}, modelRound={} ==========", runId, round);
        for (int index = 0; index < messages.size(); index++) {
            Message message = messages.get(index);
            log.info("完整会话消息[{}]: role={}, message={}",
                    index + 1, message.getMessageType(), message);
        }
        log.info("========== MCP Tool 执行后完整会话结束: runId={}, modelRound={} ==========", runId, round);
    }

    /**
     * ChatClient 会在内部自动处理“模型 Tool Call -> MCP 调用 -> 再次请求模型”。
     * 包装 ToolCallback 后，可以观察模型选中的工具、模型生成的参数以及 MCP 返回值。
     */
    private ToolCallback loggingToolCallback(String runId, ToolCallback delegate) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return delegate.getToolDefinition();
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return delegate.getToolMetadata();
            }

            @Override
            public String call(String toolInput) {
                return executeAndLog(toolInput, null);
            }

            @Override
            public String call(String toolInput, ToolContext toolContext) {
                return executeAndLog(toolInput, toolContext);
            }

            private String executeAndLog(String toolInput, ToolContext toolContext) {
                String toolName = delegate.getToolDefinition().name();
                log.info("MCP Agent 模型请求调用工具: runId={}, toolName={}, arguments={}",
                        runId, toolName, toolInput);
                try {
                    String result = toolContext == null
                            ? delegate.call(toolInput)
                            : delegate.call(toolInput, toolContext);
                    log.info("MCP Agent 工具执行完成: runId={}, toolName={}, result={}",
                            runId, toolName, result);
                    return result;
                }
                catch (RuntimeException ex) {
                    log.error("MCP Agent 工具执行失败: runId={}, toolName={}, error={}",
                            runId, toolName, ex.getMessage(), ex);
                    throw ex;
                }
            }
        };
    }

    private ToolCallback[] getToolCallbacks() {
        return mcpToolCallbackProviders.orderedStream()
                .peek(provider -> log.info("发现远程 MCP Tool Provider: providerClass={}",
                        provider.getClass().getName()))
                .flatMap(provider -> Arrays.stream(provider.getToolCallbacks()))
                .peek(callback -> log.info(
                        "发现远程 MCP Tool: name={}, callbackClass={}",
                        callback.getToolDefinition().name(),
                        callback.getClass().getName()))
                .toArray(ToolCallback[]::new);
    }

    public record McpToolInfo(
            String name,
            String description,
            String inputSchema
    ) {
    }
}
