package com.internlink.internlink_ai_service.dto.document;

import jakarta.validation.constraints.NotNull;

public class DocumentDraftRequest {

    @NotNull
    private DocumentType documentType;

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }
}
