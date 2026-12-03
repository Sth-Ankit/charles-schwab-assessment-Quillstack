package com.quillstack.web;

import com.quillstack.exception.AppException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestControllerAdvice
public class ApiErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);

    private String id(HttpServletRequest r) {
        return Optional.ofNullable((String) r.getAttribute(CorrelationIdFilter.ATTRIBUTE)).orElse("request");
    }

    @ExceptionHandler(AppException.class)
    ResponseEntity<Map<String, Object>> app(AppException e, HttpServletRequest r) {
        return ResponseEntity.status(e.status).body(Map.of("title", e.code, "status", e.status.value(), "detail", e.getMessage(), "code", e.code, "correlationId", id(r), "retryable", false));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e, HttpServletRequest r) {
        return ResponseEntity.unprocessableEntity().body(Map.of("title", "REQUEST_VALIDATION_ERROR", "status", 422, "detail", "Request validation failed", "code", "REQUEST_VALIDATION_ERROR", "correlationId", id(r)));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, Object>> db(DataAccessException e, HttpServletRequest r) {
        log.error("Database failure", e);
        return ResponseEntity.status(503).body(Map.of("title", "DEPENDENCY_UNAVAILABLE", "status", 503, "detail", "Persistence dependency unavailable", "code", "DEPENDENCY_UNAVAILABLE", "correlationId", id(r), "retryable", true));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> other(Exception e) {
        log.error("Unhandled API exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("title", "INTERNAL_ERROR", "status", 500, "detail", "An unexpected error occurred", "code", "INTERNAL_ERROR"));
    }
}
