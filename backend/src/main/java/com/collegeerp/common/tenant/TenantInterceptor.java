package com.collegeerp.common.tenant;

import com.collegeerp.common.exception.TenantMissingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

@Component
public class TenantInterceptor implements HandlerInterceptor {

    public static final String TENANT_HEADER = "X-College-ID";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String rawCollegeId = request.getHeader(TENANT_HEADER);
        if (rawCollegeId == null || rawCollegeId.isBlank()) {
            throw new TenantMissingException("TENANT_HEADER_REQUIRED", "Missing required X-College-ID header");
        }

        try {
            UUID collegeId = UUID.fromString(rawCollegeId.trim());
            TenantContext.setCollegeId(collegeId);
            return true;
        } catch (IllegalArgumentException ex) {
            throw new TenantMissingException("INVALID_TENANT_ID", "X-College-ID must be a valid UUID");
        }
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex) {
        TenantContext.clear();
    }
}