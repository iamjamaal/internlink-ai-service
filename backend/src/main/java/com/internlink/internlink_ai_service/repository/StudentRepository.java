package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.security.AccountSecurityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<Student> findByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumber(String phoneNumber);

    List<Student> findByUniversityId(Long universityId);

    Optional<AccountSecurityStatus> findSecurityStatusById(Long id);
}
