package com.internlink.internlink_ai_service.dto.university;

public class PlacementStatisticsResponse {

    private final int totalStudents;
    private final int notStartedCount;
    private final int searchingCount;
    private final int placedCount;
    private final int totalApplications;

    public PlacementStatisticsResponse(int totalStudents, int notStartedCount, int searchingCount,
                                        int placedCount, int totalApplications) {
        this.totalStudents = totalStudents;
        this.notStartedCount = notStartedCount;
        this.searchingCount = searchingCount;
        this.placedCount = placedCount;
        this.totalApplications = totalApplications;
    }

    public int getTotalStudents() {
        return totalStudents;
    }

    public int getNotStartedCount() {
        return notStartedCount;
    }

    public int getSearchingCount() {
        return searchingCount;
    }

    public int getPlacedCount() {
        return placedCount;
    }

    public int getTotalApplications() {
        return totalApplications;
    }
}
