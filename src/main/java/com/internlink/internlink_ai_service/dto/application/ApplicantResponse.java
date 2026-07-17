package com.internlink.internlink_ai_service.dto.application;

import com.internlink.internlink_ai_service.entity.Application;

import java.time.LocalDateTime;

public class ApplicantResponse {

    private final Long id;
    private final Long studentId;
    private final String studentName;
    private final String studentEmail;
    private final String status;
    private final LocalDateTime appliedAt;
    private final LocalDateTime updatedAt;

    public ApplicantResponse(Application application) {
        this.id = application.getId();
        this.studentId = application.getStudent().getId();
        this.studentName = application.getStudent().getFullName();
        this.studentEmail = application.getStudent().getEmail();
        this.status = application.getStatus().name();
        this.appliedAt = application.getAppliedAt();
        this.updatedAt = application.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
