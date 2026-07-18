package com.internlink.internlink_ai_service.dto.stage;

import jakarta.validation.constraints.NotBlank;

public class StudentMeetingLinkRequest {

    @NotBlank
    private String meetingLink;

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }
}
