package com.backend.controller;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiValidationExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElseGet(() -> exception.getBindingResult().getAllErrors().stream()
                        .map(error -> error.getDefaultMessage())
                        .filter(value -> value != null && !value.isBlank())
                        .collect(Collectors.joining(", ")));

        if (message == null || message.isBlank()) {
            message = "Request validation failed.";
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(message);
    }
}
