package com.collegeerp.common.exception;

import com.collegeerp.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

        @ExceptionHandler(TenantMissingException.class)
        public ResponseEntity<ApiResponse<Void>> handleTenantMissing(
                        TenantMissingException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error(ex.getCode(), ex.getMessage(), request.getRequestURI()));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleNotFound(
                        ResourceNotFoundException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(ApiResponse.error("RESOURCE_NOT_FOUND", ex.getMessage(),
                                                request.getRequestURI()));
        }

        @ExceptionHandler(BusinessRuleException.class)
        public ResponseEntity<ApiResponse<Void>> handleBusinessRule(
                        BusinessRuleException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(ex.getStatus())
                                .body(ApiResponse.error(ex.getCode(), ex.getMessage(), request.getRequestURI()));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiResponse<Void>> handleValidation(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {
                Map<String, String> fieldErrors = new LinkedHashMap<>();
                for (FieldError err : ex.getBindingResult().getFieldErrors()) {
                        fieldErrors.putIfAbsent(err.getField(), err.getDefaultMessage());
                }
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.validationError("Request validation failed", fieldErrors,
                                                request.getRequestURI()));
        }

        @ExceptionHandler(ConstraintViolationException.class)
        public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
                        ConstraintViolationException ex,
                        HttpServletRequest request) {
                Map<String, String> fieldErrors = new LinkedHashMap<>();
                ex.getConstraintViolations()
                                .forEach(v -> fieldErrors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.validationError("Constraint validation failed", fieldErrors,
                                                request.getRequestURI()));
        }

        @ExceptionHandler({ MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class })
        public ResponseEntity<ApiResponse<Void>> handleBadPayload(
                        Exception ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .body(ApiResponse.error("MALFORMED_REQUEST", "Invalid parameter or JSON payload",
                                                request.getRequestURI()));
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
                        AccessDeniedException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(ApiResponse.error("FORBIDDEN", "Access denied", request.getRequestURI()));
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(
                        DataIntegrityViolationException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(ApiResponse.error(
                                                "DATA_CONFLICT",
                                                "Operation conflicts with existing records or active references",
                                                request.getRequestURI()));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiResponse<Void>> handleUnexpected(
                        Exception ex,
                        HttpServletRequest request) {
                log.error("Unhandled error on {} {}", request.getMethod(), request.getRequestURI(), ex);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(ApiResponse.error("INTERNAL_ERROR", "An unexpected error occurred",
                                                request.getRequestURI()));
        }
}