package com.internlink.internlink_ai_service.dto.stage;

import com.internlink.internlink_ai_service.entity.ApplicationStageProgress;

import java.time.LocalDateTime;

public class ApplicationStageProgressResponse {

    private final Long id;
    private final int stageOrder;
    private final String stageName;
    private final String stageType;
    private final String status;
    private final String interviewLink;
    private final LocalDateTime interviewLinkExpiresAt;
    private final String studentMeetingLink;
    private final LocalDateTime decidedAt;
    private final LocalDateTime createdAt;

    public ApplicationStageProgressResponse(ApplicationStageProgress progress) {
        this.id = progress.getId();
        this.stageOrder = progress.getPipelineStage().getStageOrder();
        this.stageName = progress.getPipelineStage().getName();
        this.stageType = progress.getPipelineStage().getType().name();
        this.status = progress.getStatus().name();
        this.interviewLink = progress.getInterviewLink();
        this.interviewLinkExpiresAt = progress.getInterviewLinkExpiresAt();
        this.studentMeetingLink = progress.getStudentMeetingLink();
        this.decidedAt = progress.getDecidedAt();
        this.createdAt = progress.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public int getStageOrder() {
        return stageOrder;
    }

    public String getStageName() {
        return stageName;
    }

    public String getStageType() {
        return stageType;
    }

    public String getStatus() {
        return status;
    }

    public String getInterviewLink() {
        return interviewLink;
    }

    public LocalDateTime getInterviewLinkExpiresAt() {
        return interviewLinkExpiresAt;
    }

    public String getStudentMeetingLink() {
        return studentMeetingLink;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
