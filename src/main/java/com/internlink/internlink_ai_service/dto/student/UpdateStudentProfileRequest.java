package com.internlink.internlink_ai_service.dto.student;

import java.util.List;

public class UpdateStudentProfileRequest {

    private String fullName;
    private Long universityId;
    private String background;
    private String program;
    private String level;
    private List<String> skills;
    private List<String> careerInterests;
    private List<String> targetCompanies;
    private String preferredLocation;
    private Boolean willingToRelocate;
    private String personalEssay;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getUniversityId() {
        return universityId;
    }

    public void setUniversityId(Long universityId) {
        this.universityId = universityId;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getCareerInterests() {
        return careerInterests;
    }

    public void setCareerInterests(List<String> careerInterests) {
        this.careerInterests = careerInterests;
    }

    public List<String> getTargetCompanies() {
        return targetCompanies;
    }

    public void setTargetCompanies(List<String> targetCompanies) {
        this.targetCompanies = targetCompanies;
    }

    public String getPreferredLocation() {
        return preferredLocation;
    }

    public void setPreferredLocation(String preferredLocation) {
        this.preferredLocation = preferredLocation;
    }

    public Boolean getWillingToRelocate() {
        return willingToRelocate;
    }

    public void setWillingToRelocate(Boolean willingToRelocate) {
        this.willingToRelocate = willingToRelocate;
    }

    public String getPersonalEssay() {
        return personalEssay;
    }

    public void setPersonalEssay(String personalEssay) {
        this.personalEssay = personalEssay;
    }
}
