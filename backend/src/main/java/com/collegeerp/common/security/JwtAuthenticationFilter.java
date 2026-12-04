package com.collegeerp.common.security;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.tenant.TenantInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Empty bearer token",
                    request.getRequestURI());
            return;
        }

        UserPrincipal principal;
        try {
            principal = jwtService.parseAndExtractPrincipal(token);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Access token is invalid or expired",
                    request.getRequestURI());
            return;
        }

        // Cross-tenant header guard for tenant-scoped tokens
        if (principal.collegeId() != null) {
            String headerTenant = request.getHeader(TenantInterceptor.TENANT_HEADER);
            if (headerTenant != null && !headerTenant.isBlank()) {
                try {
                    UUID requestedCollegeId = UUID.fromString(headerTenant.trim());
                    if (!principal.collegeId().equals(requestedCollegeId)) {
                        SecurityContextHolder.clearContext();
                        writeError(
                                response,
                                HttpStatus.FORBIDDEN,
                                "CROSS_TENANT_ACCESS_DENIED",
                                "Token tenant does not match X-College-ID",
                                request.getRequestURI());
                        return;
                    }
                } catch (IllegalArgumentException ignored) {
                    // Let TenantInterceptor report INVALID_TENANT_ID (400)
                }
            }
        }

        var authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private void writeError(
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String message,
            String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiResponse.error(code, message, path));
    }
}