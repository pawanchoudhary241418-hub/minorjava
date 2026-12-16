package com.udyamsetu.web.exception;

import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.udyamsetu.dto.common.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(ApiException ex) {
        log.warn("HTTP error status={}", ex.getStatus().value());
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(ex.getStatus());
        if (ex.getHeaders() != null) {
            builder.headers(ex.getHeaders());
        }
        return builder.body(ApiResponse.fail(ex.getCode(), ex.getMessage(), ex.getDetails()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<Map<String, Object>> details = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.add(Map.of(
                    "type", "value_error",
                    "loc", List.of("body", toSnakeCase(fieldError.getField())),
                    "msg", fieldError.getDefaultMessage() == null ? "Invalid value" : fieldError.getDefaultMessage()
            ));
        }
        ex.getBindingResult().getGlobalErrors().forEach(err -> details.add(Map.of(
                "type", "value_error",
                "loc", List.of("body"),
                "msg", err.getDefaultMessage() == null ? "Invalid request" : err.getDefaultMessage()
        )));
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ApiResponse.fail("VALIDATION_ERROR", "Request validation failed", details));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        List<Map<String, Object>> details = ex.getConstraintViolations().stream()
                .map(v -> Map.<String, Object>of(
                        "type", "value_error",
                        "loc", List.of("query", v.getPropertyPath().toString()),
                        "msg", v.getMessage()
                ))
                .toList();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ApiResponse.fail("VALIDATION_ERROR", "Request validation failed", details));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleUnreadableOrBadParam(Exception ex) {
        String message = "Request validation failed";
        List<Map<String, Object>> details = List.of(Map.of(
                "type", "value_error",
                "loc", List.of("request"),
                "msg", ex instanceof HttpMessageNotReadableException readable
                        && readable.getCause() instanceof UnrecognizedPropertyException unrecognized
                        ? "Extra inputs are not permitted: " + unrecognized.getPropertyName()
                        : "Malformed or missing request input"
        ));
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ApiResponse.fail("VALIDATION_ERROR", message, details));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccessException(DataAccessException ex) {
        log.error("Database operation failed: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.fail("HTTP_ERROR", "Service is temporarily unavailable"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unhandled API error: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail("INTERNAL_SERVER_ERROR", "An unexpected error occurred"));
    }

    public static HttpHeaders bearerHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return headers;
    }

    private static String toSnakeCase(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                sb.append('_').append(Character.toLowerCase(c));
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }
}
