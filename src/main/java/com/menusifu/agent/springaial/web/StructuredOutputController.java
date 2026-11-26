package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.IntentDecision;
import com.menusifu.agent.springaial.agent.StructuredOutputService;
import com.menusifu.agent.springaial.web.dto.StructuredOutputRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent/debug")
@Profile("!prod")
public class StructuredOutputController {

    private final StructuredOutputService structuredOutputService;

    public StructuredOutputController(StructuredOutputService structuredOutputService) {
        this.structuredOutputService = structuredOutputService;
    }

    @PostMapping("/structured-output")
    public IntentDecision decide(@Valid @RequestBody StructuredOutputRequest request) {
        return structuredOutputService.decide(request.message());
    }
}
