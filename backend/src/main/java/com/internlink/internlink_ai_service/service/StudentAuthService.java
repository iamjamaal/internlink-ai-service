package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.auth.AuthResponse;
import com.internlink.internlink_ai_service.dto.auth.RegisterStudentRequest;
import com.internlink.internlink_ai_service.dto.auth.StudentLoginRequest;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.exception.EmailAlreadyExistsException;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.security.JwtService;
import com.internlink.internlink_ai_service.security.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class StudentAuthService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public StudentAuthService(StudentRepository studentRepository,
                               PasswordEncoder passwordEncoder,
                               JwtService jwtService) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterStudentRequest request) {
        if (!StringUtils.hasText(request.getEmail()) && !StringUtils.hasText(request.getPhoneNumber())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Either an email or a phone number is required");
        }
        if (StringUtils.hasText(request.getEmail()) && studentRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }
        if (StringUtils.hasText(request.getPhoneNumber())
                && studentRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new ConflictException("An account with phone number '" + request.getPhoneNumber() + "' already exists");
        }

        Student student = new Student();
        student.setFullName(request.getFullName());
        student.setEmail(request.getEmail());
        student.setPhoneNumber(request.getPhoneNumber());
        student.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        student.setConsentGivenAt(LocalDateTime.now());

        student = studentRepository.save(student);

        String identifier = student.getEmail() != null ? student.getEmail() : student.getPhoneNumber();
        String token = jwtService.generateToken(student.getId(), identifier, Role.STUDENT);
        return new AuthResponse(token, student.getId(), identifier, Role.STUDENT.name());
    }

    public AuthResponse login(StudentLoginRequest request) {
        String identifier = request.getEmail();
        Student student = studentRepository.findByEmail(identifier)
                .or(() -> studentRepository.findByPhoneNumber(identifier))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), student.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        if (student.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been suspended");
        }

        String subject = student.getEmail() != null ? student.getEmail() : student.getPhoneNumber();
        String token = jwtService.generateToken(student.getId(), subject, Role.STUDENT);
        return new AuthResponse(token, student.getId(), subject, Role.STUDENT.name());
    }
}
