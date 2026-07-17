package com.internlink.internlink_ai_service.dto.admin;

public class AdminMetricsResponse {

    private final long totalStudents;
    private final long totalCompanies;
    private final long totalUniversities;
    private final long totalListings;
    private final long openListings;
    private final long closedListings;
    private final long totalApplications;
    private final long acceptedApplications;
    private final long rejectedApplications;

    public AdminMetricsResponse(long totalStudents, long totalCompanies, long totalUniversities,
                                 long totalListings, long openListings, long closedListings,
                                 long totalApplications, long acceptedApplications, long rejectedApplications) {
        this.totalStudents = totalStudents;
        this.totalCompanies = totalCompanies;
        this.totalUniversities = totalUniversities;
        this.totalListings = totalListings;
        this.openListings = openListings;
        this.closedListings = closedListings;
        this.totalApplications = totalApplications;
        this.acceptedApplications = acceptedApplications;
        this.rejectedApplications = rejectedApplications;
    }

    public long getTotalStudents() {
        return totalStudents;
    }

    public long getTotalCompanies() {
        return totalCompanies;
    }

    public long getTotalUniversities() {
        return totalUniversities;
    }

    public long getTotalListings() {
        return totalListings;
    }

    public long getOpenListings() {
        return openListings;
    }

    public long getClosedListings() {
        return closedListings;
    }

    public long getTotalApplications() {
        return totalApplications;
    }

    public long getAcceptedApplications() {
        return acceptedApplications;
    }

    public long getRejectedApplications() {
        return rejectedApplications;
    }
}
