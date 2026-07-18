package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.auth.AuthResponse;
import com.internlink.internlink_ai_service.dto.auth.LoginRequest;
import com.internlink.internlink_ai_service.dto.auth.RegisterUniversityRequest;
import com.internlink.internlink_ai_service.dto.university.UniversityMeResponse;
import com.internlink.internlink_ai_service.entity.University;
import com.internlink.internlink_ai_service.exception.EmailAlreadyExistsException;
import com.internlink.internlink_ai_service.repository.UniversityRepository;
import com.internlink.internlink_ai_service.security.JwtService;
import com.internlink.internlink_ai_service.security.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class UniversityAuthService {

    private final UniversityRepository universityRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UniversityAuthService(UniversityRepository universityRepository,
                                  PasswordEncoder passwordEncoder,
                                  JwtService jwtService) {
        this.universityRepository = universityRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterUniversityRequest request) {
        if (universityRepository.existsByContactEmail(request.getContactEmail())) {
            throw new EmailAlreadyExistsException(request.getContactEmail());
        }

        University university = new University();
        university.setName(request.getName());
        university.setContactEmail(request.getContactEmail());
        university.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        university.setConsentGivenAt(LocalDateTime.now());

        university = universityRepository.save(university);

        String token = jwtService.generateToken(university.getId(), university.getContactEmail(), Role.UNIVERSITY);
        return new AuthResponse(token, university.getId(), university.getContactEmail(), Role.UNIVERSITY.name());
    }

    public AuthResponse login(LoginRequest request) {
        University university = universityRepository.findByContactEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), university.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (university.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been suspended");
        }

        String token = jwtService.generateToken(university.getId(), university.getContactEmail(), Role.UNIVERSITY);
        return new AuthResponse(token, university.getId(), university.getContactEmail(), Role.UNIVERSITY.name());
    }

    public UniversityMeResponse exportData(Long universityId) {
        University university = universityRepository.findById(universityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "University not found"));
        return new UniversityMeResponse(university);
    }

    @Transactional
    public void eraseAccount(Long universityId) {
        University university = universityRepository.findById(universityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "University not found"));

        university.setName("Deleted University");
        university.setContactEmail("deleted+" + university.getId() + "@deleted.internlink.local");
        university.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));

        LocalDateTime now = LocalDateTime.now();
        university.setDeletedAt(now);
        university.setSessionInvalidatedAt(now);
    }
}
