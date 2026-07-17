package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.MatchResultDto;
import com.internlink.internlink_ai_service.dto.StudentMeResponse;
import com.internlink.internlink_ai_service.dto.student.SubscribeRequest;
import com.internlink.internlink_ai_service.dto.student.UpdateStudentProfileRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.RecommendationService;
import com.internlink.internlink_ai_service.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentProfileService studentProfileService;
    private final RecommendationService recommendationService;

    public StudentController(StudentProfileService studentProfileService,
                              RecommendationService recommendationService) {
        this.studentProfileService = studentProfileService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentMeResponse me(@AuthenticationPrincipal AuthenticatedAccount account) {
        return studentProfileService.getProfile(account.id());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentMeResponse updateMe(@AuthenticationPrincipal AuthenticatedAccount account,
                                       @RequestBody UpdateStudentProfileRequest request) {
        return studentProfileService.updateProfile(account.id(), request);
    }

    @PostMapping("/me/subscription")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentMeResponse subscribe(@AuthenticationPrincipal AuthenticatedAccount account,
                                        @Valid @RequestBody SubscribeRequest request) {
        return studentProfileService.subscribe(account.id(), request.getPlan());
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasRole('STUDENT')")
    public List<MatchResultDto> recommendations(@AuthenticationPrincipal AuthenticatedAccount account) {
        return recommendationService.getRecommendationsForStudent(account.id());
    }
}
