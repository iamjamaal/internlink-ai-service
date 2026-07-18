package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.stage.ApplicationStageProgressResponse;
import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.ApplicationStageProgress;
import com.internlink.internlink_ai_service.entity.PipelineStage;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;
import com.internlink.internlink_ai_service.entity.enums.StageStatus;
import com.internlink.internlink_ai_service.entity.enums.StageType;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.repository.ApplicationRepository;
import com.internlink.internlink_ai_service.repository.ApplicationStageProgressRepository;
import com.internlink.internlink_ai_service.repository.PipelineStageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ApplicationStageService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStageProgressRepository applicationStageProgressRepository;
    private final PipelineStageRepository pipelineStageRepository;
    private final NotificationService notificationService;

    public ApplicationStageService(ApplicationRepository applicationRepository,
                                    ApplicationStageProgressRepository applicationStageProgressRepository,
                                    PipelineStageRepository pipelineStageRepository,
                                    NotificationService notificationService) {
        this.applicationRepository = applicationRepository;
        this.applicationStageProgressRepository = applicationStageProgressRepository;
        this.pipelineStageRepository = pipelineStageRepository;
        this.notificationService = notificationService;
    }

    public List<ApplicationStageProgressResponse> getStagesForEmployer(Long companyId, Long applicationId) {
        applicationRepository.findByIdAndListing_Company_Id(applicationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        return applicationStageProgressRepository
                .findByApplication_IdOrderByPipelineStage_StageOrderAsc(applicationId).stream()
                .map(ApplicationStageProgressResponse::new)
                .toList();
    }

    public List<ApplicationStageProgressResponse> getStagesForStudent(Long studentId, Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (!application.getStudent().getId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }

        return applicationStageProgressRepository
                .findByApplication_IdOrderByPipelineStage_StageOrderAsc(applicationId).stream()
                .map(ApplicationStageProgressResponse::new)
                .toList();
    }

    @Transactional
    public ApplicationStageProgressResponse setInterviewLink(Long companyId, Long applicationId,
                                                               String interviewLink, LocalDateTime expiresAt) {
        Application application = applicationRepository.findByIdAndListing_Company_Id(applicationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        ApplicationStageProgress current = currentPendingStageOrThrow(applicationId);

        if (current.getPipelineStage().getType() != StageType.INTERVIEW) {
            throw new ConflictException("The current stage is not an interview stage");
        }

        current.setInterviewLink(interviewLink);
        current.setInterviewLinkExpiresAt(expiresAt);

        notificationService.notify(application.getStudent(), NotificationType.INTERVIEW_SCHEDULED,
                "An interview link has been set for your application to " + application.getListing().getTitle());

        return new ApplicationStageProgressResponse(current);
    }

    @Transactional
    public ApplicationStageProgressResponse setStudentMeetingLink(Long studentId, Long applicationId, String meetingLink) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (!application.getStudent().getId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }

        ApplicationStageProgress current = currentPendingStageOrThrow(applicationId);

        if (current.getPipelineStage().getType() != StageType.INTERVIEW) {
            throw new ConflictException("The current stage is not an interview stage");
        }

        current.setStudentMeetingLink(meetingLink);

        return new ApplicationStageProgressResponse(current);
    }

    @Transactional
    public ApplicationStageProgressResponse decideCurrentStage(Long companyId, Long applicationId, String decisionRaw) {
        Application application = applicationRepository.findByIdAndListing_Company_Id(applicationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        ApplicationStageProgress current = currentPendingStageOrThrow(applicationId);

        String decision = decisionRaw == null ? "" : decisionRaw.toUpperCase();
        if (!decision.equals("APPROVE") && !decision.equals("REJECT")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be APPROVE or REJECT");
        }

        if (decision.equals("APPROVE")
                && current.getPipelineStage().getType() == StageType.INTERVIEW
                && current.getInterviewLinkExpiresAt() != null
                && current.getInterviewLinkExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ConflictException("The interview link has expired; issue a new link before approving this stage");
        }

        current.setDecidedAt(LocalDateTime.now());

        if (decision.equals("REJECT")) {
            current.setStatus(StageStatus.REJECTED);
            application.setStatus(ApplicationStatus.REJECTED);
            notificationService.notify(application.getStudent(), NotificationType.APPLICATION_STATUS_CHANGED,
                    "Your application for " + current.getPipelineStage().getListing().getTitle()
                            + " was not selected to proceed");
            return new ApplicationStageProgressResponse(current);
        }

        current.setStatus(StageStatus.APPROVED);

        PipelineStage currentStage = current.getPipelineStage();
        Long listingId = currentStage.getListing().getId();
        String listingTitle = currentStage.getListing().getTitle();
        int nextOrder = currentStage.getStageOrder() + 1;

        pipelineStageRepository.findByListingIdAndStageOrder(listingId, nextOrder)
                .ifPresentOrElse(nextStage -> {
                    ApplicationStageProgress next = new ApplicationStageProgress();
                    next.setApplication(application);
                    next.setPipelineStage(nextStage);
                    next.setStatus(StageStatus.PENDING);
                    applicationStageProgressRepository.save(next);
                    application.setStatus(ApplicationStatus.UNDER_REVIEW);
                    notificationService.notify(application.getStudent(), NotificationType.STAGE_TRANSITION,
                            "Your application for " + listingTitle + " has advanced to the next stage: "
                                    + nextStage.getName());
                }, () -> {
                    application.setStatus(ApplicationStatus.ACCEPTED);
                    notificationService.notify(application.getStudent(), NotificationType.APPLICATION_STATUS_CHANGED,
                            "Congratulations! You've been accepted for " + listingTitle);
                });

        return new ApplicationStageProgressResponse(current);
    }

    private ApplicationStageProgress currentPendingStageOrThrow(Long applicationId) {
        return applicationStageProgressRepository.findByApplication_IdAndStatus(applicationId, StageStatus.PENDING)
                .orElseThrow(() -> new ConflictException("This application has no stage awaiting a decision"));
    }
}
