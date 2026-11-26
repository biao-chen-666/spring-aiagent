package com.menusifu.agent.springaial.web.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record ToolCallResponse(
        String id,
        String name,
        JsonNode arguments
) {
}
