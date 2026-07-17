package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    List<Bookmark> findByStudentId(Long studentId);

    Optional<Bookmark> findByStudentIdAndListingId(Long studentId, Long listingId);

    boolean existsByStudentIdAndListingId(Long studentId, Long listingId);

    void deleteByStudentIdAndListingId(Long studentId, Long listingId);
}
