package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.AgentRunResult;
import com.menusifu.agent.springaial.agent.OrderDiagnosisAgentService;
import com.menusifu.agent.springaial.web.dto.OrderDiagnosisRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent/debug")
@Profile("!prod")
public class OrderDiagnosisController {

    private final OrderDiagnosisAgentService orderDiagnosisAgentService;

    public OrderDiagnosisController(OrderDiagnosisAgentService orderDiagnosisAgentService) {
        this.orderDiagnosisAgentService = orderDiagnosisAgentService;
    }

    @PostMapping("/order-diagnosis")
    public AgentRunResult diagnose(@Valid @RequestBody OrderDiagnosisRequest request) {
        return orderDiagnosisAgentService.diagnose(
                request.message(),
                request.scenario()
        );
    }
}
