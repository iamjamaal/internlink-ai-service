package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.CompanyDataExportResponse;
import com.internlink.internlink_ai_service.dto.CompanyMeResponse;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.CompanyAuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyRepository companyRepository;
    private final CompanyAuthService companyAuthService;

    public CompanyController(CompanyRepository companyRepository, CompanyAuthService companyAuthService) {
        this.companyRepository = companyRepository;
        this.companyAuthService = companyAuthService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYER')")
    public CompanyMeResponse me(@AuthenticationPrincipal AuthenticatedAccount account) {
        Company company = companyRepository.findById(account.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
        return new CompanyMeResponse(company);
    }

    @PostMapping("/resend-verification")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<Void> resendVerification(@AuthenticationPrincipal AuthenticatedAccount account) {
        companyAuthService.resendVerification(account.id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/export")
    @PreAuthorize("hasRole('EMPLOYER')")
    public CompanyDataExportResponse exportData(@AuthenticationPrincipal AuthenticatedAccount account) {
        return companyAuthService.exportData(account.id());
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<Void> eraseAccount(@AuthenticationPrincipal AuthenticatedAccount account) {
        companyAuthService.eraseAccount(account.id());
        return ResponseEntity.noContent().build();
    }
}
