package com.internlink.internlink_ai_service.dto.auth;

public class AuthResponse {

    private final String token;
    private final String tokenType = "Bearer";
    private final Long accountId;
    private final String email;
    private final String role;

    public AuthResponse(String token, Long accountId, String email, String role) {
        this.token = token;
        this.accountId = accountId;
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
