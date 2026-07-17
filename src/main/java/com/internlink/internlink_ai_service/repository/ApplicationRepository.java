package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByStudentId(Long studentId);

    List<Application> findByListingId(Long listingId);

    List<Application> findByListingIdAndStatus(Long listingId, ApplicationStatus status);

    Optional<Application> findByStudentIdAndListingId(Long studentId, Long listingId);

    boolean existsByStudentIdAndListingId(Long studentId, Long listingId);

    boolean existsByStudentIdAndStatus(Long studentId, ApplicationStatus status);

    Optional<Application> findByIdAndListing_Company_Id(Long id, Long companyId);

    List<Application> findByStudent_UniversityId(Long universityId);

    long countByStatus(ApplicationStatus status);
}
