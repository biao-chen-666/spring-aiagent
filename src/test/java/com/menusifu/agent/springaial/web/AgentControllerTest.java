package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.OrderAgentService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgentControllerTest {

    private final OrderAgentService agentService = new OrderAgentService(null, null, null) {
        @Override
        public String chat(String conversationId, String message) {
            return "订单 80002 因下游服务调用超时而失败。";
        }
    };

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AgentController(agentService))
            .setControllerAdvice(new ApiExceptionHandler())
            .setValidator(validator())
            .build();

    private static LocalValidatorFactoryBean validator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }

    @Test
    void shouldReturnAgentAnswer() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                        .contentType("application/json")
                        .content("{\"conversationId\":\"chat-001\",\"message\":\"帮我查询订单80002为什么失败\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("订单 80002 因下游服务调用超时而失败。"));
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                        .contentType("application/json")
                        .content("{\"conversationId\":\"chat-001\",\"message\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("message 不能为空"));
    }

    @Test
    void shouldRejectBlankConversationId() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                        .contentType("application/json")
                        .content("{\"conversationId\":\"   \",\"message\":\"查询订单80002\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("conversationId 不能为空"));
    }
}
