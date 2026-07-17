package com.internlink.internlink_ai_service.entity.enums;

import java.time.Duration;

public enum SubscriptionPlan {
    NONE(Duration.ZERO),
    WEEKLY(Duration.ofDays(7)),
    MONTHLY(Duration.ofDays(30)),
    YEARLY(Duration.ofDays(365));

    private final Duration duration;

    SubscriptionPlan(Duration duration) {
        this.duration = duration;
    }

    public Duration getDuration() {
        return duration;
    }
}
