package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.application.ApplicantResponse;
import com.internlink.internlink_ai_service.dto.application.UpdateApplicationStatusRequest;
import com.internlink.internlink_ai_service.dto.document.DocumentDraftResponse;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ApplicationService;
import com.internlink.internlink_ai_service.service.DocumentDraftService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyApplicationController {

    private final ApplicationService applicationService;
    private final DocumentDraftService documentDraftService;

    public CompanyApplicationController(ApplicationService applicationService,
                                         DocumentDraftService documentDraftService) {
        this.applicationService = applicationService;
        this.documentDraftService = documentDraftService;
    }

    @GetMapping("/listings/{listingId}/applications")
    @PreAuthorize("hasRole('EMPLOYER')")
    public List<ApplicantResponse> getApplicants(@AuthenticationPrincipal AuthenticatedAccount account,
                                                  @PathVariable Long listingId,
                                                  @RequestParam(required = false) String status) {
        return applicationService.getApplicantsForListing(account.id(), listingId, parseStatus(status));
    }

    @PatchMapping("/applications/{applicationId}/status")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ApplicantResponse updateStatus(@AuthenticationPrincipal AuthenticatedAccount account,
                                           @PathVariable Long applicationId,
                                           @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return applicationService.updateStatus(account.id(), applicationId, parseStatus(request.getStatus()));
    }

    @GetMapping("/applications/{applicationId}/documents")
    @PreAuthorize("hasRole('EMPLOYER')")
    public List<DocumentDraftResponse> getSubmittedDocuments(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @PathVariable Long applicationId) {
        return documentDraftService.listSubmittedDocumentsForCompany(account.id(), applicationId);
    }

    private ApplicationStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }
        try {
            return ApplicationStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid application status: " + status);
        }
    }
}
