package com.menusifu.agent.springaial.web;

import com.menusifu.agent.springaial.agent.StructuredOutputException;
import com.menusifu.agent.springaial.agent.AgentExecutionException;
import com.menusifu.agent.springaial.agent.McpClientUnavailableException;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("请求参数不合法");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler({NonTransientAiException.class, TransientAiException.class})
    ResponseEntity<Map<String, String>> handleModelFailure(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "模型服务暂时不可用"));
    }

    @ExceptionHandler(StructuredOutputException.class)
    ResponseEntity<Map<String, String>> handleStructuredOutputFailure(
            StructuredOutputException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(AgentExecutionException.class)
    ResponseEntity<Map<String, String>> handleAgentExecutionFailure(
            AgentExecutionException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(McpClientUnavailableException.class)
    ResponseEntity<Map<String, String>> handleMcpClientUnavailable(
            McpClientUnavailableException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", exception.getMessage()));
    }
}
