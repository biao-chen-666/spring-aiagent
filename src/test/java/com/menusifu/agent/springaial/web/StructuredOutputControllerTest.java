package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.IntentDecision;
import com.menusifu.agent.springaial.agent.NextAction;
import com.menusifu.agent.springaial.agent.OrderIntent;
import com.menusifu.agent.springaial.agent.StructuredOutputService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StructuredOutputControllerTest {

    private final StructuredOutputService service = new StructuredOutputService(null) {
        @Override
        public IntentDecision decide(String message) {
            return new IntentDecision(
                    OrderIntent.QUERY_ORDER_FAILURE,
                    100043L,
                    NextAction.CALL_TOOL,
                    List.of()
            );
        }
    };

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new StructuredOutputController(service))
            .setControllerAdvice(new ApiExceptionHandler())
            .setValidator(validator())
            .build();

    private static LocalValidatorFactoryBean validator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }

    @Test
    void shouldReturnIntentDecision() throws Exception {
        mockMvc.perform(post("/api/agent/debug/structured-output")
                        .contentType("application/json")
                        .content("{\"message\":\"查询 100043 订单为什么失败\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("QUERY_ORDER_FAILURE"))
                .andExpect(jsonPath("$.orderId").value(100043))
                .andExpect(jsonPath("$.nextAction").value("CALL_TOOL"))
                .andExpect(jsonPath("$.missingFields").isEmpty());
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {
        mockMvc.perform(post("/api/agent/debug/structured-output")
                        .contentType("application/json")
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("message 不能为空"));
    }
}
