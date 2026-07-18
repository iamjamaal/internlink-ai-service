package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.document.DocumentDraftRequest;
import com.internlink.internlink_ai_service.dto.document.DocumentDraftResponse;
import com.internlink.internlink_ai_service.dto.document.EditDraftRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.DocumentDraftService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students/applications/{applicationId}/documents")
public class DocumentController {

    private final DocumentDraftService documentDraftService;

    public DocumentController(DocumentDraftService documentDraftService) {
        this.documentDraftService = documentDraftService;
    }

    @PostMapping("/draft")
    @PreAuthorize("hasRole('STUDENT')")
    public DocumentDraftResponse draft(@AuthenticationPrincipal AuthenticatedAccount account,
                                        @PathVariable Long applicationId,
                                        @Valid @RequestBody DocumentDraftRequest request) {
        return documentDraftService.generateDraft(account.id(), applicationId, request.getDocumentType());
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<DocumentDraftResponse> list(@AuthenticationPrincipal AuthenticatedAccount account,
                                             @PathVariable Long applicationId) {
        return documentDraftService.listOwnDocuments(account.id(), applicationId);
    }

    @PatchMapping("/{documentId}")
    @PreAuthorize("hasRole('STUDENT')")
    public DocumentDraftResponse edit(@AuthenticationPrincipal AuthenticatedAccount account,
                                       @PathVariable Long applicationId,
                                       @PathVariable Long documentId,
                                       @Valid @RequestBody EditDraftRequest request) {
        return documentDraftService.editDraft(account.id(), applicationId, documentId, request.getDraftText());
    }

    @PostMapping("/{documentId}/approve")
    @PreAuthorize("hasRole('STUDENT')")
    public DocumentDraftResponse approve(@AuthenticationPrincipal AuthenticatedAccount account,
                                          @PathVariable Long applicationId,
                                          @PathVariable Long documentId) {
        return documentDraftService.approveDocument(account.id(), applicationId, documentId);
    }

    @PostMapping("/{documentId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public DocumentDraftResponse submit(@AuthenticationPrincipal AuthenticatedAccount account,
                                         @PathVariable Long applicationId,
                                         @PathVariable Long documentId) {
        return documentDraftService.submitDocument(account.id(), applicationId, documentId);
    }
}
