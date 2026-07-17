package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.student.UpdateStudentProfileRequest;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.entity.enums.SubscriptionPlan;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class StudentProfileService {

    private final StudentRepository studentRepository;
    private final UniversityRepository universityRepository;

    public StudentProfileService(StudentRepository studentRepository, UniversityRepository universityRepository) {
        this.studentRepository = studentRepository;
        this.universityRepository = universityRepository;
    }

    public StudentMeResponse getProfile(Long studentId) {
        return new StudentMeResponse(findOrThrow(studentId));
    }

    @Transactional
    public StudentMeResponse updateProfile(Long studentId, UpdateStudentProfileRequest request) {
        Student student = findOrThrow(studentId);

        if (request.getFullName() != null) student.setFullName(request.getFullName());
        if (request.getUniversityId() != null) {
            University university = universityRepository.findById(request.getUniversityId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "University not found"));
            student.setUniversity(university);
        }
        if (request.getBackground() != null) student.setBackground(request.getBackground());
        if (request.getProgram() != null) student.setProgram(request.getProgram());
        if (request.getLevel() != null) student.setLevel(request.getLevel());
        if (request.getSkills() != null) student.setSkills(request.getSkills());
        if (request.getCareerInterests() != null) student.setCareerInterests(request.getCareerInterests());
        if (request.getTargetCompanies() != null) student.setTargetCompanies(request.getTargetCompanies());
        if (request.getPreferredLocation() != null) student.setPreferredLocation(request.getPreferredLocation());
        if (request.getWillingToRelocate() != null) student.setWillingToRelocate(request.getWillingToRelocate());
        if (request.getPersonalEssay() != null) student.setPersonalEssay(request.getPersonalEssay());

        return new StudentMeResponse(student);
    }

    @Transactional
    public StudentMeResponse subscribe(Long studentId, SubscriptionPlan plan) {
        if (plan == SubscriptionPlan.NONE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A specific plan must be selected to subscribe");
        }

        Student student = findOrThrow(studentId);
        student.setSubscriptionPlan(plan);
        student.setSubscriptionActive(true);
        student.setSubscriptionExpiresAt(LocalDateTime.now().plus(plan.getDuration()));
        return new StudentMeResponse(student);
    }

    private Student findOrThrow(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
