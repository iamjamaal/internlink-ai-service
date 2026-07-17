package com.internlink.internlink_ai_service.dto.listing;

import com.internlink.internlink_ai_service.entity.Listing;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ListingResponse {

    private final Long id;
    private final Long companyId;
    private final String companyName;
    private final String title;
    private final String description;
    private final String duration;
    private final String location;
    private final boolean remote;
    private final String industry;
    private final LocalDate deadline;
    private final String allowance;
    private final String status;
    private final boolean multiStage;
    private final List<String> requiredSkills;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public ListingResponse(Listing listing) {
        this.id = listing.getId();
        this.companyId = listing.getCompany().getId();
        this.companyName = listing.getCompany().getCompanyName();
        this.title = listing.getTitle();
        this.description = listing.getDescription();
        this.duration = listing.getDuration();
        this.location = listing.getLocation();
        this.remote = listing.isRemote();
        this.industry = listing.getIndustry();
        this.deadline = listing.getDeadline();
        this.allowance = listing.getAllowance();
        this.status = listing.getStatus().name();
        this.multiStage = listing.isMultiStage();
        this.requiredSkills = new ArrayList<>(listing.getRequiredSkills());
        this.createdAt = listing.getCreatedAt();
        this.updatedAt = listing.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getDuration() {
        return duration;
    }

    public String getLocation() {
        return location;
    }

    public boolean isRemote() {
        return remote;
    }

    public String getIndustry() {
        return industry;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public String getAllowance() {
        return allowance;
    }

    public String getStatus() {
        return status;
    }

    public boolean isMultiStage() {
        return multiStage;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
