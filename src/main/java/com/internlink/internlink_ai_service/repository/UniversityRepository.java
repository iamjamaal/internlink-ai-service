package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.University;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UniversityRepository extends JpaRepository<University, Long> {

    Optional<University> findByContactEmail(String contactEmail);

    boolean existsByContactEmail(String contactEmail);

    boolean existsByIdAndSuspendedTrue(Long id);
}
