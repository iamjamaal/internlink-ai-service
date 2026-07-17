package com.internlink.internlink_ai_service.dto.application;

import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;

import java.time.LocalDateTime;

public class ApplicationResponse {

    private final Long id;
    private final Long listingId;
    private final String listingTitle;
    private final Long companyId;
    private final String companyName;
    private final String status;
    private final boolean promptSubscription;
    private final LocalDateTime appliedAt;
    private final LocalDateTime updatedAt;

    public ApplicationResponse(Application application) {
        this.id = application.getId();
        this.listingId = application.getListing().getId();
        this.listingTitle = application.getListing().getTitle();
        this.companyId = application.getListing().getCompany().getId();
        this.companyName = application.getListing().getCompany().getCompanyName();
        this.status = application.getStatus().name();
        this.promptSubscription = application.getStatus() == ApplicationStatus.ACCEPTED
                && !application.getStudent().isSubscriptionActive();
        this.appliedAt = application.getAppliedAt();
        this.updatedAt = application.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getListingId() {
        return listingId;
    }

    public String getListingTitle() {
        return listingTitle;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getStatus() {
        return status;
    }

    public boolean isPromptSubscription() {
        return promptSubscription;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
