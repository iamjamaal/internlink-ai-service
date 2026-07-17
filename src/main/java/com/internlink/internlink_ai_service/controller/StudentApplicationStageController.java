package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.stage.ApplicationStageProgressResponse;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ApplicationStageService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students/applications/{applicationId}/stages")
public class StudentApplicationStageController {

    private final ApplicationStageService applicationStageService;

    public StudentApplicationStageController(ApplicationStageService applicationStageService) {
        this.applicationStageService = applicationStageService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationStageProgressResponse> getStages(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @PathVariable Long applicationId) {
        return applicationStageService.getStagesForStudent(account.id(), applicationId);
    }
}
