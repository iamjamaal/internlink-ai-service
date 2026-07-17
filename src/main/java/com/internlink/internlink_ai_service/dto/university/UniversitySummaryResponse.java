package com.internlink.internlink_ai_service.dto.university;

import com.internlink.internlink_ai_service.entity.University;

public class UniversitySummaryResponse {

    private final Long id;
    private final String name;

    public UniversitySummaryResponse(University university) {
        this.id = university.getId();
        this.name = university.getName();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
