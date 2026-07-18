package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.security.AccountSecurityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<Company> findByVerificationToken(String verificationToken);

    Optional<AccountSecurityStatus> findSecurityStatusById(Long id);
}
