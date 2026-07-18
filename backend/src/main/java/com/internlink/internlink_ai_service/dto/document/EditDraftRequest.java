package com.internlink.internlink_ai_service.dto.document;

import jakarta.validation.constraints.NotBlank;

public class EditDraftRequest {

    @NotBlank
    private String draftText;

    public String getDraftText() {
        return draftText;
    }

    public void setDraftText(String draftText) {
        this.draftText = draftText;
    }
}
