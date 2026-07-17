package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.auth.AuthResponse;
import com.internlink.internlink_ai_service.dto.auth.LoginRequest;
import com.internlink.internlink_ai_service.entity.Admin;
import com.internlink.internlink_ai_service.repository.AdminRepository;
import com.internlink.internlink_ai_service.security.JwtService;
import com.internlink.internlink_ai_service.security.Role;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AdminAuthService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AdminAuthService(AdminRepository adminRepository,
                             PasswordEncoder passwordEncoder,
                             JwtService jwtService) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse login(LoginRequest request) {
        Admin admin = adminRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(admin.getId(), admin.getEmail(), Role.ADMIN);
        return new AuthResponse(token, admin.getId(), admin.getEmail(), Role.ADMIN.name());
    }
}
