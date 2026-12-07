package com.collegeerp.notifications.controller;

import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.notifications.domain.NotificationLogEntity;
import com.collegeerp.notifications.service.NotificationDispatchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationDispatchService notificationService;

    public NotificationController(NotificationDispatchService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')")
    public ApiResponse<List<NotificationLogEntity>> listNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID recipientFilter = principal.role() == UserRole.PARENT ? principal.userId() : null;
        return ApiResponse.ok(notificationService.listRecent(recipientFilter), request.getRequestURI());
    }
}
