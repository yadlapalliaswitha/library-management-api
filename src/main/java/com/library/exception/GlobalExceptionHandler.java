package com.library.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global exception handler.
 *
 * FIX: The original used a sealed interface (ApiError) with two record subtypes.
 * While sealed interfaces compile on Java 21, Jackson cannot serialize an interface
 * type without explicit @JsonTypeInfo configuration — it would produce an empty {} or
 * throw an InvalidDefinitionException at runtime.
 *
 * Solution: Replace the sealed interface hierarchy with two concrete record types
 * (ErrorResponse and ValidationErrorResponse). Each handler returns its specific
 * concrete type, so Jackson serializes them correctly with no extra configuration.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // --- Simple error response (status, error label, message, timestamp) ---
    public record ErrorResponse(
            int status,
            String error,
            String message,
            LocalDateTime timestamp
    ) {}

    // --- Validation error response (groups field-level errors by field name) ---
    public record ValidationErrorResponse(
            int status,
            String error,
            Map<String, String> fieldErrors,
            LocalDateTime timestamp
    ) {}

    // --- 404: Resource not found ---
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        log.warn("Not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse(404, "Not Found", ex.getMessage(), LocalDateTime.now()));
    }

    // --- 409: Business rule violation (book not available, already returned) ---
    @ExceptionHandler(BookNotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleBookNotAvailable(BookNotAvailableException ex) {
        log.warn("Conflict: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponse(409, "Conflict", ex.getMessage(), LocalDateTime.now()));
    }

    // --- 400: Bean Validation failures — grouped by field ---
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getAllErrors().stream()
                .filter(e -> e instanceof FieldError)
                .map(e -> (FieldError) e)
                .collect(Collectors.toMap(
                        FieldError::getField,
                        FieldError::getDefaultMessage,
                        (a, b) -> a)); // keep first on duplicate field

        return ResponseEntity.badRequest().body(
                new ValidationErrorResponse(400, "Validation Failed", fieldErrors, LocalDateTime.now()));
    }

    // --- 401: Bad username or password ---
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                new ErrorResponse(401, "Unauthorized", "Invalid username or password", LocalDateTime.now()));
    }

    // --- 409: Duplicate resource (duplicate ISBN, username) ---
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponse(409, "Conflict", ex.getMessage(), LocalDateTime.now()));
    }

    // --- 500: Catch-all ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ErrorResponse(500, "Internal Server Error", "An unexpected error occurred", LocalDateTime.now()));
    }
}