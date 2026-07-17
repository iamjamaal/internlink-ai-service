package com.internlink.internlink_ai_service.dto.university;

import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.PlacementStatus;

public class StudentPlacementResponse {

    private final Long studentId;
    private final String fullName;
    private final String email;
    private final String program;
    private final String level;
    private final String placementStatus;
    private final int applicationCount;

    public StudentPlacementResponse(Student student, PlacementStatus placementStatus, int applicationCount) {
        this.studentId = student.getId();
        this.fullName = student.getFullName();
        this.email = student.getEmail();
        this.program = student.getProgram();
        this.level = student.getLevel();
        this.placementStatus = placementStatus.name();
        this.applicationCount = applicationCount;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getProgram() {
        return program;
    }

    public String getLevel() {
        return level;
    }

    public String getPlacementStatus() {
        return placementStatus;
    }

    public int getApplicationCount() {
        return applicationCount;
    }
}
