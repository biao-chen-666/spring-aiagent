package com.menusifu.agent.springaial.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AgentConfiguration {

    @Bean
    ChatMemory orderChatMemory() {
        return MessageWindowChatMemory.builder()
                //.maxMessages(20)
                .build();
    }

    @Bean
    ChatClient orderChatClient(ChatClient.Builder builder,
                               OrderTools orderTools,
                               ChatMemory orderChatMemory) {
        return builder
                .defaultSystem("""
                        你是餐饮 SaaS 的订单查询助手。
                        涉及订单状态、备注或失败原因时，必须调用 queryOrder，不能凭常识猜测。
                        只能根据工具返回的数据回答；未找到订单时明确说明当前商户下未找到，不能暗示其他商户的数据。
                        不要要求或猜测商户 ID，商户身份由服务端可信上下文提供。
                        回答简洁、准确，并使用中文。
                        """)
                .defaultTools(orderTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(orderChatMemory).build())
                .build();
    }
}
