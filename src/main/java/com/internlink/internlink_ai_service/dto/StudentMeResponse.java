package com.internlink.internlink_ai_service.dto;

import com.internlink.internlink_ai_service.entity.Student;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StudentMeResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phoneNumber;
    private final Long universityId;
    private final String universityName;
    private final String background;
    private final String program;
    private final String level;
    private final List<String> skills;
    private final List<String> careerInterests;
    private final List<String> targetCompanies;
    private final String preferredLocation;
    private final boolean willingToRelocate;
    private final String personalEssay;
    private final String subscriptionPlan;
    private final boolean subscriptionActive;
    private final LocalDateTime subscriptionExpiresAt;
    private final int freeApplicationsRemaining;
    private final boolean suspended;
    private final LocalDateTime createdAt;

    public StudentMeResponse(Student student) {
        this.id = student.getId();
        this.fullName = student.getFullName();
        this.email = student.getEmail();
        this.phoneNumber = student.getPhoneNumber();
        this.universityId = student.getUniversity() != null ? student.getUniversity().getId() : null;
        this.universityName = student.getUniversity() != null ? student.getUniversity().getName() : null;
        this.background = student.getBackground();
        this.program = student.getProgram();
        this.level = student.getLevel();
        this.skills = new ArrayList<>(student.getSkills());
        this.careerInterests = new ArrayList<>(student.getCareerInterests());
        this.targetCompanies = new ArrayList<>(student.getTargetCompanies());
        this.preferredLocation = student.getPreferredLocation();
        this.willingToRelocate = student.isWillingToRelocate();
        this.personalEssay = student.getPersonalEssay();
        this.subscriptionPlan = student.getSubscriptionPlan().name();
        this.subscriptionActive = student.isSubscriptionActive();
        this.subscriptionExpiresAt = student.getSubscriptionExpiresAt();
        this.freeApplicationsRemaining = student.getFreeApplicationsRemaining();
        this.suspended = student.isSuspended();
        this.createdAt = student.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Long getUniversityId() {
        return universityId;
    }

    public String getUniversityName() {
        return universityName;
    }

    public String getBackground() {
        return background;
    }

    public String getProgram() {
        return program;
    }

    public String getLevel() {
        return level;
    }

    public List<String> getSkills() {
        return skills;
    }

    public List<String> getCareerInterests() {
        return careerInterests;
    }

    public List<String> getTargetCompanies() {
        return targetCompanies;
    }

    public String getPreferredLocation() {
        return preferredLocation;
    }

    public boolean isWillingToRelocate() {
        return willingToRelocate;
    }

    public String getPersonalEssay() {
        return personalEssay;
    }

    public String getSubscriptionPlan() {
        return subscriptionPlan;
    }

    public boolean isSubscriptionActive() {
        return subscriptionActive;
    }

    public LocalDateTime getSubscriptionExpiresAt() {
        return subscriptionExpiresAt;
    }

    public int getFreeApplicationsRemaining() {
        return freeApplicationsRemaining;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
