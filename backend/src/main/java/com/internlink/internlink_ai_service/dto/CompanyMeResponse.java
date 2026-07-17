package com.internlink.internlink_ai_service.dto;

import com.internlink.internlink_ai_service.entity.Company;

import java.time.LocalDateTime;

public class CompanyMeResponse {

    private final Long id;
    private final String companyName;
    private final String email;
    private final String phoneNumber;
    private final boolean verified;
    private final String description;
    private final String website;
    private final boolean suspended;
    private final LocalDateTime createdAt;

    public CompanyMeResponse(Company company) {
        this.id = company.getId();
        this.companyName = company.getCompanyName();
        this.email = company.getEmail();
        this.phoneNumber = company.getPhoneNumber();
        this.verified = company.isVerified();
        this.description = company.getDescription();
        this.website = company.getWebsite();
        this.suspended = company.isSuspended();
        this.createdAt = company.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public boolean isVerified() {
        return verified;
    }

    public String getDescription() {
        return description;
    }

    public String getWebsite() {
        return website;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
