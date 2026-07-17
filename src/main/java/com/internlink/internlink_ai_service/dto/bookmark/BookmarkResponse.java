package com.internlink.internlink_ai_service.dto.bookmark;

import com.internlink.internlink_ai_service.entity.Bookmark;

import java.time.LocalDateTime;

public class BookmarkResponse {

    private final Long id;
    private final Long listingId;
    private final String listingTitle;
    private final String companyName;
    private final LocalDateTime createdAt;

    public BookmarkResponse(Bookmark bookmark) {
        this.id = bookmark.getId();
        this.listingId = bookmark.getListing().getId();
        this.listingTitle = bookmark.getListing().getTitle();
        this.companyName = bookmark.getListing().getCompany().getCompanyName();
        this.createdAt = bookmark.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getListingId() {
        return listingId;
    }

    public String getListingTitle() {
        return listingTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
