package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.university.CompanyEngagementResponse;
import com.internlink.internlink_ai_service.dto.university.PlacementStatisticsResponse;
import com.internlink.internlink_ai_service.dto.university.StudentPlacementResponse;
import com.internlink.internlink_ai_service.dto.university.UniversityMeResponse;
import com.internlink.internlink_ai_service.dto.university.UniversitySummaryResponse;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.UniversityAuthService;
import com.internlink.internlink_ai_service.service.UniversityDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/universities")
public class UniversityController {

    private final UniversityRepository universityRepository;
    private final UniversityDashboardService universityDashboardService;
    private final UniversityAuthService universityAuthService;

    public UniversityController(UniversityRepository universityRepository,
                                 UniversityDashboardService universityDashboardService,
                                 UniversityAuthService universityAuthService) {
        this.universityRepository = universityRepository;
        this.universityDashboardService = universityDashboardService;
        this.universityAuthService = universityAuthService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<UniversitySummaryResponse> list() {
        return universityRepository.findAll().stream()
                .map(UniversitySummaryResponse::new)
                .toList();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public UniversityMeResponse me(@AuthenticationPrincipal AuthenticatedAccount account) {
        return universityDashboardService.getProfile(account.id());
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public List<StudentPlacementResponse> students(@AuthenticationPrincipal AuthenticatedAccount account) {
        return universityDashboardService.getStudents(account.id());
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public PlacementStatisticsResponse statistics(@AuthenticationPrincipal AuthenticatedAccount account) {
        return universityDashboardService.getStatistics(account.id());
    }

    @GetMapping("/companies")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public List<CompanyEngagementResponse> companies(@AuthenticationPrincipal AuthenticatedAccount account) {
        return universityDashboardService.getCompanyEngagement(account.id());
    }

    @GetMapping("/me/export")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public UniversityMeResponse exportData(@AuthenticationPrincipal AuthenticatedAccount account) {
        return universityAuthService.exportData(account.id());
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('UNIVERSITY')")
    public ResponseEntity<Void> eraseAccount(@AuthenticationPrincipal AuthenticatedAccount account) {
        universityAuthService.eraseAccount(account.id());
        return ResponseEntity.noContent().build();
    }
}
