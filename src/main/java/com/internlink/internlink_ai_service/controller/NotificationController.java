package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.notification.NotificationResponse;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<NotificationResponse> list(@AuthenticationPrincipal AuthenticatedAccount account) {
        return notificationService.getForStudent(account.id());
    }
}
