package com.internlink.internlink_ai_service.dto.document;

import com.internlink.internlink_ai_service.entity.Document;

public class DocumentDraftResponse {

    private final Long id;
    private final String documentType;
    private final String status;
    private final String draftText;

    public DocumentDraftResponse(Document document) {
        this.id = document.getId();
        this.documentType = document.getDocumentType().name();
        this.status = document.getStatus().name();
        this.draftText = document.getDraftText();
    }

    public Long getId() {
        return id;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getStatus() {
        return status;
    }

    public String getDraftText() {
        return draftText;
    }
}
