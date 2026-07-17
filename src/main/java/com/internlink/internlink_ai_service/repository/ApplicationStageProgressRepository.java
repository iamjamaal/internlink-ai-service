package com.internlink.internlink_ai_service.repository;

import com.internlink.internlink_ai_service.entity.ApplicationStageProgress;
import com.internlink.internlink_ai_service.entity.enums.StageStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationStageProgressRepository extends JpaRepository<ApplicationStageProgress, Long> {

    List<ApplicationStageProgress> findByApplicationId(Long applicationId);

    List<ApplicationStageProgress> findByApplication_IdOrderByPipelineStage_StageOrderAsc(Long applicationId);

    Optional<ApplicationStageProgress> findByApplication_IdAndStatus(Long applicationId, StageStatus status);
}
