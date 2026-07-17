package com.internlink.internlink_ai_service.dto.notification;

import com.internlink.internlink_ai_service.entity.Notification;

import java.time.LocalDateTime;

public class NotificationResponse {

    private final Long id;
    private final String type;
    private final String message;
    private final LocalDateTime createdAt;

    public NotificationResponse(Notification notification) {
        this.id = notification.getId();
        this.type = notification.getType().name();
        this.message = notification.getMessage();
        this.createdAt = notification.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
