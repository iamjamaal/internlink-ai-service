package com.internlink.internlink_ai_service.dto;

import java.util.List;

public class StudentProfileDto {
    private String program;
    private List<String> skills;
    private List<String> careerInterests;
    private String preferredLocation;
    private String workSetup; // Remote, Hybrid, On-site
    private Boolean willingToRelocate;

    public String getProgram() { return program; }
    public void setProgram(String program) { this.program = program; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public List<String> getCareerInterests() { return careerInterests; }
    public void setCareerInterests(List<String> careerInterests) { this.careerInterests = careerInterests; }

    public String getPreferredLocation() { return preferredLocation; }
    public void setPreferredLocation(String preferredLocation) { this.preferredLocation = preferredLocation; }

    public String getWorkSetup() { return workSetup; }
    public void setWorkSetup(String workSetup) { this.workSetup = workSetup; }

    public Boolean getWillingToRelocate() { return willingToRelocate; }
    public void setWillingToRelocate(Boolean willingToRelocate) { this.willingToRelocate = willingToRelocate; }
}