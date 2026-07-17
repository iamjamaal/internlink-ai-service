package com.internlink.internlink_ai_service.security;

import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import org.springframework.stereotype.Component;

@Component
public class SuspensionChecker {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final UniversityRepository universityRepository;

    public SuspensionChecker(StudentRepository studentRepository,
                              CompanyRepository companyRepository,
                              UniversityRepository universityRepository) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.universityRepository = universityRepository;
    }

    public boolean isSuspended(AuthenticatedAccount account) {
        return switch (account.role()) {
            case STUDENT -> studentRepository.existsByIdAndSuspendedTrue(account.id());
            case EMPLOYER -> companyRepository.existsByIdAndSuspendedTrue(account.id());
            case UNIVERSITY -> universityRepository.existsByIdAndSuspendedTrue(account.id());
            case ADMIN -> false;
        };
    }
}
