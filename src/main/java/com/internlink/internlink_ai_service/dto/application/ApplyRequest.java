package com.internlink.internlink_ai_service.dto.application;

import jakarta.validation.constraints.NotNull;

public class ApplyRequest {

    @NotNull
    private Long listingId;

    public Long getListingId() {
        return listingId;
    }

    public void setListingId(Long listingId) {
        this.listingId = listingId;
    }
}
