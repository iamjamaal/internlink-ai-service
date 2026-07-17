package com.internlink.internlink_ai_service.security;

public record AuthenticatedAccount(Long id, String email, Role role) {
}
