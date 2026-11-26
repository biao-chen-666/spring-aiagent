package com.menusifu.agent.springaial.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 学习用途：演示模型结构化输出、Java 规则校验和一次格式修正重试。
 */
@Service
@Profile("!prod")
public class StructuredOutputService {

    private static final Logger log = LoggerFactory.getLogger(StructuredOutputService.class);
    private static final String USER_FRIENDLY_ERROR = "暂时无法识别你的请求，请换一种方式描述";
    private static final String BASE_INSTRUCTIONS = """
            你是订单请求意图分类器，只负责分析用户意图，不执行工具，也不编造订单数据。
            支持的意图：
            - QUERY_ORDER：查询订单信息或状态。
            - QUERY_ORDER_FAILURE：查询订单失败原因。
            - UNKNOWN：与现有订单查询能力无关或无法判断。

            决策规则：
            - 用户提供订单号且需要查询时，nextAction 使用 CALL_TOOL。
            - 用户要查询但没有提供订单号时，nextAction 使用 ASK_CLARIFICATION，orderId 为 null，missingFields 包含 orderId。
            - UNKNOWN 使用 DIRECT_ANSWER，不得使用 CALL_TOOL。
            - 只返回结构化结果，不要回答用户问题。

            输出必须符合以下格式：
            """;

    private final ChatClient chatClient;
    private final BeanOutputConverter<IntentDecision> outputConverter =
            new BeanOutputConverter<>(IntentDecision.class);

    public StructuredOutputService(ChatModel chatModel) {
        this.chatClient = chatModel == null ? null : ChatClient.create(chatModel);
    }

    public IntentDecision decide(String message) {
        try {
            return convertAndValidate(requestModel(message, false));
        }
        catch (InvalidModelOutputException firstException) {
            log.warn("第一次结构化输出无效，准备让模型修正: {}", firstException.getMessage());

            try {
                return convertAndValidate(requestModel(message, true));
            }
            catch (InvalidModelOutputException secondException) {
                log.error("结构化输出重试后仍然无效", secondException);
                throw new StructuredOutputException(USER_FRIENDLY_ERROR, secondException);
            }
        }
    }

    protected String requestModel(String message, boolean correctionRetry) {
        String correction = correctionRetry
                ? "\n上一次输出无法转换或违反规则。这是最后一次机会，请严格按照格式重新输出。\n"
                : "\n";

        String content = chatClient.prompt()
                .messages(
                        new SystemMessage(BASE_INSTRUCTIONS
                                + outputConverter.getFormat()
                                + correction),
                        new UserMessage(message)
                )
                .call()
                .content();

        if (content == null || content.isBlank()) {
            throw new InvalidModelOutputException("模型返回内容为空");
        }
        return content;
    }

    private IntentDecision convertAndValidate(String content) {
        IntentDecision decision;
        try {
            decision = outputConverter.convert(content);
        }
        catch (RuntimeException exception) {
            throw new InvalidModelOutputException("模型返回内容无法转换为 IntentDecision", exception);
        }

        validate(decision);
        return decision;
    }

    private void validate(IntentDecision decision) {
        if (decision == null) {
            throw new InvalidModelOutputException("模型返回的决策为空");
        }
        if (decision.intent() == null || decision.nextAction() == null) {
            throw new InvalidModelOutputException("intent 和 nextAction 不能为空");
        }
        if (decision.orderId() != null && decision.orderId() <= 0) {
            throw new InvalidModelOutputException("orderId 必须大于 0");
        }
        if (decision.nextAction() == NextAction.CALL_TOOL && decision.orderId() == null) {
            throw new InvalidModelOutputException("CALL_TOOL 时 orderId 不能为空");
        }
        if (decision.nextAction() == NextAction.ASK_CLARIFICATION
                && !safeMissingFields(decision).contains("orderId")) {
            throw new InvalidModelOutputException("询问订单号时 missingFields 必须包含 orderId");
        }
        if (decision.intent() == OrderIntent.UNKNOWN
                && decision.nextAction() == NextAction.CALL_TOOL) {
            throw new InvalidModelOutputException("UNKNOWN 意图不能调用工具");
        }
    }

    private List<String> safeMissingFields(IntentDecision decision) {
        return decision.missingFields() == null ? List.of() : decision.missingFields();
    }
}
