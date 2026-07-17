package com.internlink.internlink_ai_service.dto.stage;

import jakarta.validation.constraints.NotBlank;

public class StageDecisionRequest {

    @NotBlank
    private String decision;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }
}
