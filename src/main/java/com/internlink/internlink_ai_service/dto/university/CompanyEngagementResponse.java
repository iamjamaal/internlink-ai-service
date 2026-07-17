package com.internlink.internlink_ai_service.dto.university;

public class CompanyEngagementResponse {

    private final Long companyId;
    private final String companyName;
    private final int applicationCount;
    private final int acceptedCount;

    public CompanyEngagementResponse(Long companyId, String companyName, int applicationCount, int acceptedCount) {
        this.companyId = companyId;
        this.companyName = companyName;
        this.applicationCount = applicationCount;
        this.acceptedCount = acceptedCount;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public int getApplicationCount() {
        return applicationCount;
    }

    public int getAcceptedCount() {
        return acceptedCount;
    }
}
