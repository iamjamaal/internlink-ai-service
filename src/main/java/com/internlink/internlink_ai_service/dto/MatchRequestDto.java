package com.internlink.internlink_ai_service.dto;

import java.util.List;

public class MatchRequestDto {
    private StudentProfileDto student;
    private List<InternshipDto> internships;

    public StudentProfileDto getStudent() { return student; }
    public void setStudent(StudentProfileDto student) { this.student = student; }

    public List<InternshipDto> getInternships() { return internships; }
    public void setInternships(List<InternshipDto> internships) { this.internships = internships; }
}