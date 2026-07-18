package com.internlink.internlink_ai_service.dto;

import com.internlink.internlink_ai_service.dto.listing.ListingResponse;

import java.util.List;

public class CompanyDataExportResponse {

    private final CompanyMeResponse profile;
    private final List<ListingResponse> listings;

    public CompanyDataExportResponse(CompanyMeResponse profile, List<ListingResponse> listings) {
        this.profile = profile;
        this.listings = listings;
    }

    public CompanyMeResponse getProfile() {
        return profile;
    }

    public List<ListingResponse> getListings() {
        return listings;
    }
}
