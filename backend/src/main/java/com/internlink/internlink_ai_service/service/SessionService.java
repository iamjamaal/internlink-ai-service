package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.entity.Admin;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.repository.AdminRepository;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class SessionService {

    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final UniversityRepository universityRepository;
    private final AdminRepository adminRepository;

    public SessionService(StudentRepository studentRepository,
                           CompanyRepository companyRepository,
                           UniversityRepository universityRepository,
                           AdminRepository adminRepository) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.universityRepository = universityRepository;
        this.adminRepository = adminRepository;
    }

    @Transactional
    public void invalidateCurrentSession(AuthenticatedAccount account) {
        LocalDateTime now = LocalDateTime.now();

        switch (account.role()) {
            case STUDENT -> {
                Student student = studentRepository.findById(account.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
                student.setSessionInvalidatedAt(now);
            }
            case EMPLOYER -> {
                Company company = companyRepository.findById(account.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
                company.setSessionInvalidatedAt(now);
            }
            case UNIVERSITY -> {
                University university = universityRepository.findById(account.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
                university.setSessionInvalidatedAt(now);
            }
            case ADMIN -> {
                Admin admin = adminRepository.findById(account.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
                admin.setSessionInvalidatedAt(now);
            }
        }
    }
}
