package com.internlink.internlink_ai_service.security;

import java.time.LocalDateTime;

public interface AccountSecurityStatus {

    boolean isSuspended();

    LocalDateTime getDeletedAt();

    LocalDateTime getSessionInvalidatedAt();
}
