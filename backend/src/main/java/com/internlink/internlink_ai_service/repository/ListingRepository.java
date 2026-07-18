package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.enums.ListingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<Listing, Long> {

    List<Listing> findByCompanyId(Long companyId);

    @EntityGraph(attributePaths = {"company", "requiredSkills"})
    List<Listing> findByStatusAndCompany_SuspendedFalse(ListingStatus status);

    Optional<Listing> findByIdAndCompanyId(Long id, Long companyId);

    long countByStatus(ListingStatus status);
}
