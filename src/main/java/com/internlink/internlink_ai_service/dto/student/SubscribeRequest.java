package com.internlink.internlink_ai_service.dto.student;

import com.internlink.internlink_ai_service.entity.enums.SubscriptionPlan;
import jakarta.validation.constraints.NotNull;

public class SubscribeRequest {

    @NotNull
    private SubscriptionPlan plan;

    public SubscriptionPlan getPlan() {
        return plan;
    }

    public void setPlan(SubscriptionPlan plan) {
        this.plan = plan;
    }
}
