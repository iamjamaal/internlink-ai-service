package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.stage.ApplicationStageProgressResponse;
import com.internlink.internlink_ai_service.dto.stage.StudentMeetingLinkRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ApplicationStageService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PutMapping("/current/meeting-link")
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationStageProgressResponse setMeetingLink(@AuthenticationPrincipal AuthenticatedAccount account,
                                                            @PathVariable Long applicationId,
                                                            @Valid @RequestBody StudentMeetingLinkRequest request) {
        return applicationStageService.setStudentMeetingLink(account.id(), applicationId, request.getMeetingLink());
    }
}
