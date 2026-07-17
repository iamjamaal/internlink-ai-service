package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.Document;
import com.internlink.internlink_ai_service.entity.enums.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByApplicationId(Long applicationId);

    List<Document> findByApplicationIdAndStatus(Long applicationId, DocumentStatus status);

    Optional<Document> findByIdAndApplicationId(Long id, Long applicationId);
}
