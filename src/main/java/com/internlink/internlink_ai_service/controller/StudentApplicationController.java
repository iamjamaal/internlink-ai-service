package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.application.ApplicationResponse;
import com.internlink.internlink_ai_service.dto.application.ApplyRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/applications")
public class StudentApplicationController {

    private final ApplicationService applicationService;

    public StudentApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApplicationResponse> apply(@AuthenticationPrincipal AuthenticatedAccount account,
                                                       @Valid @RequestBody ApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.apply(account.id(), request.getListingId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationResponse> listOwn(@AuthenticationPrincipal AuthenticatedAccount account) {
        return applicationService.getOwnApplications(account.id());
    }
}
