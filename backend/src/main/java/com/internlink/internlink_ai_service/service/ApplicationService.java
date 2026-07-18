package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.application.ApplicantResponse;
import com.internlink.internlink_ai_service.dto.application.ApplicationResponse;
import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.ApplicationStageProgress;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.PipelineStage;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.ApplicationStatus;
import com.internlink.internlink_ai_service.entity.enums.ListingStatus;
import com.internlink.internlink_ai_service.entity.enums.NotificationType;
import com.internlink.internlink_ai_service.entity.enums.StageStatus;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.repository.ApplicationRepository;
import com.internlink.internlink_ai_service.repository.ApplicationStageProgressRepository;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import com.internlink.internlink_ai_service.repository.PipelineStageRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ListingRepository listingRepository;
    private final StudentRepository studentRepository;
    private final PipelineStageRepository pipelineStageRepository;
    private final ApplicationStageProgressRepository applicationStageProgressRepository;
    private final NotificationService notificationService;

    public ApplicationService(ApplicationRepository applicationRepository,
                               ListingRepository listingRepository,
                               StudentRepository studentRepository,
                               PipelineStageRepository pipelineStageRepository,
                               ApplicationStageProgressRepository applicationStageProgressRepository,
                               NotificationService notificationService) {
        this.applicationRepository = applicationRepository;
        this.listingRepository = listingRepository;
        this.studentRepository = studentRepository;
        this.pipelineStageRepository = pipelineStageRepository;
        this.applicationStageProgressRepository = applicationStageProgressRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ApplicationResponse apply(Long studentId, Long listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        if (listing.getStatus() != ListingStatus.OPEN || listing.getCompany().isSuspended()) {
            throw new ConflictException("This listing is no longer accepting applications");
        }

        if (applicationRepository.existsByStudentIdAndListingId(studentId, listingId)) {
            throw new ConflictException("You have already applied to this listing");
        }

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        if (!student.isSubscriptionActive()
                && applicationRepository.existsByStudentIdAndStatus(studentId, ApplicationStatus.ACCEPTED)) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "You've been accepted to an internship; subscribe to continue applying to new listings");
        }

        if (!student.isSubscriptionActive() && student.getFreeApplicationsRemaining() <= 0) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Free application limit reached; subscribe to continue applying");
        }

        Application application = new Application();
        application.setStudent(student);
        application.setListing(listing);
        application.setStatus(ApplicationStatus.APPLIED);
        application = applicationRepository.save(application);

        if (!student.isSubscriptionActive()) {
            student.setFreeApplicationsRemaining(student.getFreeApplicationsRemaining() - 1);
            studentRepository.save(student);
        }

        List<PipelineStage> stages = pipelineStageRepository.findByListingIdOrderByStageOrderAsc(listingId);
        if (!stages.isEmpty()) {
            ApplicationStageProgress progress = new ApplicationStageProgress();
            progress.setApplication(application);
            progress.setPipelineStage(stages.get(0));
            progress.setStatus(StageStatus.PENDING);
            applicationStageProgressRepository.save(progress);

            application.setStatus(ApplicationStatus.UNDER_REVIEW);
        }

        return new ApplicationResponse(application);
    }

    public List<ApplicationResponse> getOwnApplications(Long studentId) {
        return applicationRepository.findByStudentId(studentId).stream()
                .map(ApplicationResponse::new)
                .toList();
    }

    public List<ApplicantResponse> getApplicantsForListing(Long companyId, Long listingId, ApplicationStatus statusFilter) {
        listingRepository.findByIdAndCompanyId(listingId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        List<Application> applications = statusFilter != null
                ? applicationRepository.findByListingIdAndStatus(listingId, statusFilter)
                : applicationRepository.findByListingId(listingId);

        return applications.stream().map(ApplicantResponse::new).toList();
    }

    @Transactional
    public ApplicantResponse updateStatus(Long companyId, Long applicationId, ApplicationStatus newStatus) {
        if (newStatus != ApplicationStatus.ACCEPTED && newStatus != ApplicationStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Application status can only be updated to ACCEPTED or REJECTED");
        }

        Application application = applicationRepository.findByIdAndListing_Company_Id(applicationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (!applicationStageProgressRepository.findByApplicationId(applicationId).isEmpty()) {
            throw new ConflictException(
                    "This application is enrolled in a multi-stage pipeline; use the stage decision endpoint instead");
        }

        application.setStatus(newStatus);
        notificationService.notify(application.getStudent(), NotificationType.APPLICATION_STATUS_CHANGED,
                "Your application for " + application.getListing().getTitle() + " is now " + newStatus.name());
        return new ApplicantResponse(application);
    }
}
