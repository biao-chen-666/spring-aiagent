package com.menusifu.agent.springaial.agent;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StructuredOutputServiceTest {

    @Test
    void shouldConvertValidStructuredOutput() {
        StubStructuredOutputService service = new StubStructuredOutputService("""
                {
                  "intent": "QUERY_ORDER_FAILURE",
                  "orderId": 100043,
                  "nextAction": "CALL_TOOL",
                  "missingFields": []
                }
                """);

        IntentDecision decision = service.decide("查询 100043 订单为什么失败");

        assertThat(decision.intent()).isEqualTo(OrderIntent.QUERY_ORDER_FAILURE);
        assertThat(decision.orderId()).isEqualTo(100043L);
        assertThat(decision.nextAction()).isEqualTo(NextAction.CALL_TOOL);
        assertThat(service.calls()).isEqualTo(1);
    }

    @Test
    void shouldRetryOnceWhenFirstOutputIsNotJson() {
        StubStructuredOutputService service = new StubStructuredOutputService(
                "好的，我来查询",
                """
                        {
                          "intent": "QUERY_ORDER",
                          "orderId": null,
                          "nextAction": "ASK_CLARIFICATION",
                          "missingFields": ["orderId"]
                        }
                        """
        );

        IntentDecision decision = service.decide("我的订单怎么了");

        assertThat(decision.nextAction()).isEqualTo(NextAction.ASK_CLARIFICATION);
        assertThat(decision.missingFields()).containsExactly("orderId");
        assertThat(service.calls()).isEqualTo(2);
        assertThat(service.lastCorrectionRetry()).isTrue();
    }

    @Test
    void shouldRejectContradictoryDecisionAndStopAfterOneRetry() {
        String contradictoryOutput = """
                {
                  "intent": "QUERY_ORDER",
                  "orderId": null,
                  "nextAction": "CALL_TOOL",
                  "missingFields": []
                }
                """;
        StubStructuredOutputService service = new StubStructuredOutputService(
                contradictoryOutput,
                contradictoryOutput
        );

        assertThatThrownBy(() -> service.decide("查询订单"))
                .isInstanceOf(StructuredOutputException.class)
                .hasMessage("暂时无法识别你的请求，请换一种方式描述");
        assertThat(service.calls()).isEqualTo(2);
    }

    private static final class StubStructuredOutputService extends StructuredOutputService {

        private final Queue<String> responses = new ArrayDeque<>();
        private int calls;
        private boolean lastCorrectionRetry;

        private StubStructuredOutputService(String... responses) {
            super(null);
            this.responses.addAll(java.util.List.of(responses));
        }

        @Override
        protected String requestModel(String message, boolean correctionRetry) {
            calls++;
            lastCorrectionRetry = correctionRetry;
            return responses.remove();
        }

        private int calls() {
            return calls;
        }

        private boolean lastCorrectionRetry() {
            return lastCorrectionRetry;
        }
    }
}
