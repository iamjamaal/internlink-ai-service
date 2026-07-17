package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.stage.ApplicationStageProgressResponse;
import com.internlink.internlink_ai_service.dto.stage.CreateStageRequest;
import com.internlink.internlink_ai_service.dto.stage.InterviewLinkRequest;
import com.internlink.internlink_ai_service.dto.stage.StageDecisionRequest;
import com.internlink.internlink_ai_service.dto.stage.StageResponse;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ApplicationStageService;
import com.internlink.internlink_ai_service.service.PipelineStageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyStageController {

    private final PipelineStageService pipelineStageService;
    private final ApplicationStageService applicationStageService;

    public CompanyStageController(PipelineStageService pipelineStageService,
                                   ApplicationStageService applicationStageService) {
        this.pipelineStageService = pipelineStageService;
        this.applicationStageService = applicationStageService;
    }

    @PostMapping("/listings/{listingId}/stages")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<StageResponse> addStage(@AuthenticationPrincipal AuthenticatedAccount account,
                                                   @PathVariable Long listingId,
                                                   @Valid @RequestBody CreateStageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pipelineStageService.addStage(account.id(), listingId, request));
    }

    @GetMapping("/listings/{listingId}/stages")
    @PreAuthorize("hasRole('EMPLOYER')")
    public List<StageResponse> listStages(@AuthenticationPrincipal AuthenticatedAccount account,
                                           @PathVariable Long listingId) {
        return pipelineStageService.getStages(account.id(), listingId);
    }

    @GetMapping("/applications/{applicationId}/stages")
    @PreAuthorize("hasRole('EMPLOYER')")
    public List<ApplicationStageProgressResponse> getApplicationStages(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PathVariable Long applicationId) {
        return applicationStageService.getStagesForEmployer(account.id(), applicationId);
    }

    @PutMapping("/applications/{applicationId}/stages/current/interview-link")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ApplicationStageProgressResponse setInterviewLink(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @PathVariable Long applicationId,
                                                              @Valid @RequestBody InterviewLinkRequest request) {
        return applicationStageService.setInterviewLink(account.id(), applicationId,
                request.getInterviewLink(), request.getInterviewLinkExpiresAt());
    }

    @PostMapping("/applications/{applicationId}/stages/current/decision")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ApplicationStageProgressResponse decideCurrentStage(@AuthenticationPrincipal AuthenticatedAccount account,
                                                                @PathVariable Long applicationId,
                                                                @Valid @RequestBody StageDecisionRequest request) {
        return applicationStageService.decideCurrentStage(account.id(), applicationId, request.getDecision());
    }
}
