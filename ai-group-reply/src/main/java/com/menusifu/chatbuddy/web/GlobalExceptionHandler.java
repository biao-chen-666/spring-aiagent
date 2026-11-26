package com.menusifu.chatbuddy.web;

import com.menusifu.chatbuddy.reply.InvalidModelResponseException;
import com.menusifu.chatbuddy.reply.ReplyModelException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage())
        );
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_REQUEST",
                "请求参数不正确",
                fieldErrors,
                Instant.now()
        ));
    }

    @ExceptionHandler({InvalidModelResponseException.class, ReplyModelException.class})
    public ResponseEntity<ApiError> handleAiFailure(Exception exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ApiError(
                "AI_GENERATION_FAILED",
                "AI 回复生成失败，请稍后重试",
                Map.of(),
                Instant.now()
        ));
    }
}
