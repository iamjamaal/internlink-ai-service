package com.internlink.internlink_ai_service.dto.university;

import com.internlink.internlink_ai_service.entity.University;

import java.time.LocalDateTime;

public class UniversityMeResponse {

    private final Long id;
    private final String name;
    private final String contactEmail;
    private final boolean suspended;
    private final LocalDateTime createdAt;

    public UniversityMeResponse(University university) {
        this.id = university.getId();
        this.name = university.getName();
        this.contactEmail = university.getContactEmail();
        this.suspended = university.isSuspended();
        this.createdAt = university.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
