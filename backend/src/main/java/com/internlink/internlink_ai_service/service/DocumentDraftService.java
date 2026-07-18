package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.document.DocumentDraftResponse;
import com.internlink.internlink_ai_service.dto.document.DocumentType;
import com.internlink.internlink_ai_service.entity.Application;
import com.internlink.internlink_ai_service.entity.Document;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.DocumentStatus;
import com.internlink.internlink_ai_service.exception.ConflictException;
import com.internlink.internlink_ai_service.repository.ApplicationRepository;
import com.internlink.internlink_ai_service.repository.DocumentRepository;
import com.internlink.internlink_ai_service.service.ai.AiDraftGenerator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DocumentDraftService {

    private final ApplicationRepository applicationRepository;
    private final DocumentRepository documentRepository;
    private final AiDraftGenerator aiDraftGenerator;

    public DocumentDraftService(ApplicationRepository applicationRepository,
                                 DocumentRepository documentRepository,
                                 AiDraftGenerator aiDraftGenerator) {
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.aiDraftGenerator = aiDraftGenerator;
    }

    @Transactional
    public DocumentDraftResponse generateDraft(Long studentId, Long applicationId, DocumentType documentType) {
        Application application = findOwnApplicationOrThrow(studentId, applicationId);

        String draftText = aiDraftGenerator.generateDraft(buildPrompt(application, documentType));

        Document document = new Document();
        document.setApplication(application);
        document.setDocumentType(documentType);
        document.setDraftText(draftText);
        document = documentRepository.save(document);

        return new DocumentDraftResponse(document);
    }

    public List<DocumentDraftResponse> listOwnDocuments(Long studentId, Long applicationId) {
        findOwnApplicationOrThrow(studentId, applicationId);
        return documentRepository.findByApplicationId(applicationId).stream()
                .map(DocumentDraftResponse::new)
                .toList();
    }

    @Transactional
    public DocumentDraftResponse editDraft(Long studentId, Long applicationId, Long documentId, String draftText) {
        findOwnApplicationOrThrow(studentId, applicationId);
        Document document = findOwnDocumentOrThrow(applicationId, documentId);

        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw new ConflictException("Only a document in DRAFT status can be edited");
        }

        document.setDraftText(draftText);
        return new DocumentDraftResponse(document);
    }

    @Transactional
    public DocumentDraftResponse approveDocument(Long studentId, Long applicationId, Long documentId) {
        findOwnApplicationOrThrow(studentId, applicationId);
        Document document = findOwnDocumentOrThrow(applicationId, documentId);

        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw new ConflictException("Only a document in DRAFT status can be approved");
        }

        document.setStatus(DocumentStatus.APPROVED);
        return new DocumentDraftResponse(document);
    }

    @Transactional
    public DocumentDraftResponse submitDocument(Long studentId, Long applicationId, Long documentId) {
        findOwnApplicationOrThrow(studentId, applicationId);
        Document document = findOwnDocumentOrThrow(applicationId, documentId);

        if (document.getStatus() != DocumentStatus.APPROVED) {
            throw new ConflictException("A document must be approved before it can be submitted");
        }

        document.setStatus(DocumentStatus.SUBMITTED);
        return new DocumentDraftResponse(document);
    }

    public List<DocumentDraftResponse> listSubmittedDocumentsForCompany(Long companyId, Long applicationId) {
        applicationRepository.findByIdAndListing_Company_Id(applicationId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        return documentRepository.findByApplicationIdAndStatus(applicationId, DocumentStatus.SUBMITTED).stream()
                .map(DocumentDraftResponse::new)
                .toList();
    }

    private Application findOwnApplicationOrThrow(Long studentId, Long applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (!application.getStudent().getId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
        return application;
    }

    private Document findOwnDocumentOrThrow(Long applicationId, Long documentId) {
        return documentRepository.findByIdAndApplicationId(documentId, applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    private String buildPrompt(Application application, DocumentType documentType) {
        Student student = application.getStudent();
        Listing listing = application.getListing();

        StringBuilder prompt = new StringBuilder();
        prompt.append("Draft a ").append(documentLabel(documentType))
                .append(" for an internship application. This is an assisted draft the student will review, ")
                .append("edit, and approve before submitting anywhere - write in the student's voice, first person.\n\n");

        prompt.append("Student profile:\n");
        prompt.append("- Name: ").append(student.getFullName()).append('\n');
        if (student.getProgram() != null) {
            prompt.append("- Program: ").append(student.getProgram()).append('\n');
        }
        if (student.getLevel() != null) {
            prompt.append("- Level: ").append(student.getLevel()).append('\n');
        }
        if (!student.getSkills().isEmpty()) {
            prompt.append("- Skills: ").append(String.join(", ", student.getSkills())).append('\n');
        }
        if (!student.getCareerInterests().isEmpty()) {
            prompt.append("- Career interests: ").append(String.join(", ", student.getCareerInterests())).append('\n');
        }
        if (student.getPersonalEssay() != null) {
            prompt.append("- Personal essay: ").append(student.getPersonalEssay()).append('\n');
        }

        prompt.append("\nTarget opportunity:\n");
        prompt.append("- Company: ").append(listing.getCompany().getCompanyName()).append('\n');
        prompt.append("- Role: ").append(listing.getTitle()).append('\n');
        if (listing.getDescription() != null) {
            prompt.append("- Description: ").append(listing.getDescription()).append('\n');
        }

        return prompt.toString();
    }

    private String documentLabel(DocumentType documentType) {
        return switch (documentType) {
            case COVER_LETTER -> "cover letter";
            case APPLICATION_ESSAY -> "application essay";
            case INTRO_EMAIL -> "introduction email";
        };
    }
}
