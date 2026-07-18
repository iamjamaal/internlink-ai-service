package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.auth.AuthResponse;
import com.internlink.internlink_ai_service.dto.auth.LoginRequest;
import com.internlink.internlink_ai_service.dto.auth.RegisterCompanyRequest;
import com.internlink.internlink_ai_service.dto.auth.RegisterStudentRequest;
import com.internlink.internlink_ai_service.dto.auth.RegisterUniversityRequest;
import com.internlink.internlink_ai_service.dto.auth.StudentLoginRequest;
import com.internlink.internlink_ai_service.dto.auth.VerifyEmailRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.AdminAuthService;
import com.internlink.internlink_ai_service.service.CompanyAuthService;
import com.internlink.internlink_ai_service.service.SessionService;
import com.internlink.internlink_ai_service.service.StudentAuthService;
import com.internlink.internlink_ai_service.service.UniversityAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final StudentAuthService studentAuthService;
    private final CompanyAuthService companyAuthService;
    private final UniversityAuthService universityAuthService;
    private final AdminAuthService adminAuthService;
    private final SessionService sessionService;

    public AuthController(StudentAuthService studentAuthService,
                           CompanyAuthService companyAuthService,
                           UniversityAuthService universityAuthService,
                           AdminAuthService adminAuthService,
                           SessionService sessionService) {
        this.studentAuthService = studentAuthService;
        this.companyAuthService = companyAuthService;
        this.universityAuthService = universityAuthService;
        this.adminAuthService = adminAuthService;
        this.sessionService = sessionService;
    }

    @PostMapping("/students/register")
    public ResponseEntity<AuthResponse> registerStudent(@Valid @RequestBody RegisterStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentAuthService.register(request));
    }

    @PostMapping("/students/login")
    public ResponseEntity<AuthResponse> loginStudent(@Valid @RequestBody StudentLoginRequest request) {
        return ResponseEntity.ok(studentAuthService.login(request));
    }

    @PostMapping("/companies/register")
    public ResponseEntity<AuthResponse> registerCompany(@Valid @RequestBody RegisterCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyAuthService.register(request));
    }

    @PostMapping("/companies/login")
    public ResponseEntity<AuthResponse> loginCompany(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(companyAuthService.login(request));
    }

    @PostMapping("/companies/verify-email")
    public ResponseEntity<Void> verifyCompanyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        companyAuthService.verifyEmail(request.getToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/universities/register")
    public ResponseEntity<AuthResponse> registerUniversity(@Valid @RequestBody RegisterUniversityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(universityAuthService.register(request));
    }

    @PostMapping("/universities/login")
    public ResponseEntity<AuthResponse> loginUniversity(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(universityAuthService.login(request));
    }

    @PostMapping("/admins/login")
    public ResponseEntity<AuthResponse> loginAdmin(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(adminAuthService.login(request));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedAccount account) {
        sessionService.invalidateCurrentSession(account);
        return ResponseEntity.noContent().build();
    }
}
