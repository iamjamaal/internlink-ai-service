package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.PipelineStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PipelineStageRepository extends JpaRepository<PipelineStage, Long> {

    List<PipelineStage> findByListingIdOrderByStageOrderAsc(Long listingId);

    Optional<PipelineStage> findByListingIdAndStageOrder(Long listingId, int stageOrder);
}
