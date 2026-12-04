package com.collegeerp.auth;

import com.collegeerp.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RbacProbeController {

    @GetMapping("/api/v1/super-admin/_probe")
    public ApiResponse<Map<String, String>> superAdminProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "SUPER_ADMIN"), request.getRequestURI());
    }

    @GetMapping("/api/v1/admin/_probe")
    public ApiResponse<Map<String, String>> adminProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "COLLEGE_ADMIN"), request.getRequestURI());
    }

    @GetMapping("/api/v1/coe/_probe")
    public ApiResponse<Map<String, String>> coeProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "COE"), request.getRequestURI());
    }

    @GetMapping("/api/v1/hod/_probe")
    public ApiResponse<Map<String, String>> hodProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "HOD"), request.getRequestURI());
    }

    @GetMapping("/api/v1/faculty/_probe")
    public ApiResponse<Map<String, String>> facultyProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "FACULTY"), request.getRequestURI());
    }

    @GetMapping("/api/v1/accounts/_probe")
    public ApiResponse<Map<String, String>> accountsProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "ACCOUNTS"), request.getRequestURI());
    }

    @GetMapping("/api/v1/parent/_probe")
    public ApiResponse<Map<String, String>> parentProbe(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("scope", "PARENT"), request.getRequestURI());
    }
}