package com.menusifu.agent.springaial.agent;

import java.util.List;

public record IntentDecision(
        OrderIntent intent,
        Long orderId,
        NextAction nextAction,
        List<String> missingFields
) {
}
