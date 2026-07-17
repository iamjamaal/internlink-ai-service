package com.internlink.internlink_ai_service.dto.bookmark;

import jakarta.validation.constraints.NotNull;

public class BookmarkRequest {

    @NotNull
    private Long listingId;

    public Long getListingId() {
        return listingId;
    }

    public void setListingId(Long listingId) {
        this.listingId = listingId;
    }
}
