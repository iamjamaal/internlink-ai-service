package com.internlink.internlink_ai_service.security;

import com.internlink.internlink_ai_service.repository.AdminRepository;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;

@Component
public class SuspensionChecker {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final UniversityRepository universityRepository;
    private final AdminRepository adminRepository;

    public SuspensionChecker(StudentRepository studentRepository,
                              CompanyRepository companyRepository,
                              UniversityRepository universityRepository,
                              AdminRepository adminRepository) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.universityRepository = universityRepository;
        this.adminRepository = adminRepository;
    }

    public boolean isBlocked(AuthenticatedAccount account, Date issuedAt) {
        return switch (account.role()) {
            case STUDENT -> isBlocked(studentRepository.findSecurityStatusById(account.id()).orElse(null), issuedAt);
            case EMPLOYER -> isBlocked(companyRepository.findSecurityStatusById(account.id()).orElse(null), issuedAt);
            case UNIVERSITY -> isBlocked(universityRepository.findSecurityStatusById(account.id()).orElse(null), issuedAt);
            case ADMIN -> isRevoked(adminRepository.findSessionInvalidatedAtById(account.id()).orElse(null), issuedAt);
        };
    }

    private boolean isBlocked(AccountSecurityStatus status, Date issuedAt) {
        if (status == null) {
            return true;
        }
        return status.isSuspended() || status.getDeletedAt() != null || isRevoked(status.getSessionInvalidatedAt(), issuedAt);
    }

    private boolean isRevoked(LocalDateTime sessionInvalidatedAt, Date issuedAt) {
        return sessionInvalidatedAt != null && issuedAt.toInstant().isBefore(
                sessionInvalidatedAt.atZone(java.time.ZoneId.systemDefault()).toInstant());
    }
}
