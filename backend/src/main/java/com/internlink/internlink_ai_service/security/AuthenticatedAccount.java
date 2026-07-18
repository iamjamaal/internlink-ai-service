package com.internlink.internlink_ai_service.security;

import java.util.Date;

public record AuthenticatedAccount(Long id, String email, Role role, Date issuedAt) {
}
