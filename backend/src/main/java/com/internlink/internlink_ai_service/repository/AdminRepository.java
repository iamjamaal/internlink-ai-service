package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByEmail(String email);

    @Query("select a.sessionInvalidatedAt from Admin a where a.id = :id")
    Optional<LocalDateTime> findSessionInvalidatedAtById(@Param("id") Long id);
}
