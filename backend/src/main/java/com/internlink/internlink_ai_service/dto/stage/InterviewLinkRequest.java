package com.internlink.internlink_ai_service.dto.stage;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public class InterviewLinkRequest {

    @NotBlank
    private String interviewLink;

    @Future
    private LocalDateTime interviewLinkExpiresAt;

    public String getInterviewLink() {
        return interviewLink;
    }

    public void setInterviewLink(String interviewLink) {
        this.interviewLink = interviewLink;
    }

    public LocalDateTime getInterviewLinkExpiresAt() {
        return interviewLinkExpiresAt;
    }

    public void setInterviewLinkExpiresAt(LocalDateTime interviewLinkExpiresAt) {
        this.interviewLinkExpiresAt = interviewLinkExpiresAt;
    }
}
