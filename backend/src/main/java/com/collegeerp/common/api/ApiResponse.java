package com.collegeerp.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        Instant timestamp,
        String path) {
    public static <T> ApiResponse<T> ok(T data, String path) {
        return new ApiResponse<>(true, data, null, Instant.now(), path);
    }

    public static <T> ApiResponse<T> created(T data, String path) {
        return new ApiResponse<>(true, data, null, Instant.now(), path);
    }

    public static <T> ApiResponse<T> error(String code, String message, String path) {
        return new ApiResponse<>(false, null, ApiError.of(code, message), Instant.now(), path);
    }

    public static <T> ApiResponse<T> validationError(
            String message,
            Map<String, String> fieldErrors,
            String path) {
        return new ApiResponse<>(false, null, ApiError.validation(message, fieldErrors), Instant.now(), path);
    }
}