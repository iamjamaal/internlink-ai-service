package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.CompanyDataExportResponse;
import com.internlink.internlink_ai_service.dto.CompanyMeResponse;
import com.internlink.internlink_ai_service.dto.auth.AuthResponse;
import com.internlink.internlink_ai_service.dto.auth.LoginRequest;
import com.internlink.internlink_ai_service.dto.auth.RegisterCompanyRequest;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.exception.EmailAlreadyExistsException;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.security.JwtService;
import com.internlink.internlink_ai_service.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class CompanyAuthService {

    private static final Logger log = LoggerFactory.getLogger(CompanyAuthService.class);
    private static final int VERIFICATION_TOKEN_VALIDITY_HOURS = 24;

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ListingService listingService;

    public CompanyAuthService(CompanyRepository companyRepository,
                               PasswordEncoder passwordEncoder,
                               JwtService jwtService,
                               ListingService listingService) {
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.listingService = listingService;
    }

    public AuthResponse register(RegisterCompanyRequest request) {
        if (companyRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        Company company = new Company();
        company.setCompanyName(request.getCompanyName());
        company.setEmail(request.getEmail());
        company.setPhoneNumber(request.getPhoneNumber());
        company.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        company.setConsentGivenAt(LocalDateTime.now());
        issueVerificationToken(company);

        company = companyRepository.save(company);
        sendVerificationEmail(company);

        String token = jwtService.generateToken(company.getId(), company.getEmail(), Role.EMPLOYER);
        return new AuthResponse(token, company.getId(), company.getEmail(), Role.EMPLOYER.name());
    }

    @Transactional
    public void verifyEmail(String token) {
        Company company = companyRepository.findByVerificationToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification token"));

        if (company.getVerificationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification token");
        }

        company.setVerified(true);
        company.setVerificationToken(null);
        company.setVerificationTokenExpiresAt(null);
    }

    @Transactional
    public void resendVerification(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));

        if (company.isVerified()) {
            throw new ConflictException("Company is already verified");
        }

        issueVerificationToken(company);
        sendVerificationEmail(company);
    }

    private void issueVerificationToken(Company company) {
        company.setVerificationToken(UUID.randomUUID().toString());
        company.setVerificationTokenExpiresAt(LocalDateTime.now().plusHours(VERIFICATION_TOKEN_VALIDITY_HOURS));
    }

    private void sendVerificationEmail(Company company) {
        log.info("Verification email queued for company {}", company.getId());
    }

    public AuthResponse login(LoginRequest request) {
        Company company = companyRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), company.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (company.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been suspended");
        }

        String token = jwtService.generateToken(company.getId(), company.getEmail(), Role.EMPLOYER);
        return new AuthResponse(token, company.getId(), company.getEmail(), Role.EMPLOYER.name());
    }

    public CompanyDataExportResponse exportData(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
        return new CompanyDataExportResponse(new CompanyMeResponse(company), listingService.getOwnListings(companyId));
    }

    @Transactional
    public void eraseAccount(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));

        company.setCompanyName("Deleted Company");
        company.setEmail("deleted+" + company.getId() + "@deleted.internlink.local");
        company.setPhoneNumber(null);
        company.setDescription(null);
        company.setWebsite(null);
        company.setVerificationToken(null);
        company.setVerificationTokenExpiresAt(null);
        company.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        company.setSuspended(true);

        LocalDateTime now = LocalDateTime.now();
        company.setDeletedAt(now);
        company.setSessionInvalidatedAt(now);
    }
}
