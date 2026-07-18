package com.internlink.internlink_ai_service.dto.student;

import jakarta.validation.constraints.NotBlank;

public class DeviceTokenRequest {

    @NotBlank
    private String fcmToken;

    public String getFcmToken() {
        return fcmToken;
    }

    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }
}
