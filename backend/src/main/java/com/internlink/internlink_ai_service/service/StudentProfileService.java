package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.student.StudentDataExportResponse;
import com.internlink.internlink_ai_service.dto.student.UpdateStudentProfileRequest;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.entity.enums.SubscriptionPlan;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class StudentProfileService {

    private final StudentRepository studentRepository;
    private final UniversityRepository universityRepository;
    private final ApplicationService applicationService;
    private final BookmarkService bookmarkService;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    public StudentProfileService(StudentRepository studentRepository,
                                  UniversityRepository universityRepository,
                                  ApplicationService applicationService,
                                  BookmarkService bookmarkService,
                                  NotificationService notificationService,
                                  PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.universityRepository = universityRepository;
        this.applicationService = applicationService;
        this.bookmarkService = bookmarkService;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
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

    @Transactional
    public StudentMeResponse registerDeviceToken(Long studentId, String fcmToken) {
        Student student = findOrThrow(studentId);
        student.setFcmToken(fcmToken);
        return new StudentMeResponse(student);
    }

    public StudentDataExportResponse exportData(Long studentId) {
        Student student = findOrThrow(studentId);
        return new StudentDataExportResponse(
                new StudentMeResponse(student),
                applicationService.getOwnApplications(studentId),
                bookmarkService.getOwnBookmarks(studentId),
                notificationService.getForStudent(studentId));
    }

    @Transactional
    public void eraseAccount(Long studentId) {
        Student student = findOrThrow(studentId);

        student.setFullName("Deleted Student");
        student.setEmail(null);
        student.setPhoneNumber(null);
        student.setProgram(null);
        student.setLevel(null);
        student.setBackground(null);
        student.setPreferredLocation(null);
        student.setPersonalEssay(null);
        student.setSkills(new ArrayList<>());
        student.setCareerInterests(new ArrayList<>());
        student.setTargetCompanies(new ArrayList<>());
        student.setFcmToken(null);
        student.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        student.setSubscriptionActive(false);

        LocalDateTime now = LocalDateTime.now();
        student.setDeletedAt(now);
        student.setSessionInvalidatedAt(now);
    }

    private Student findOrThrow(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
