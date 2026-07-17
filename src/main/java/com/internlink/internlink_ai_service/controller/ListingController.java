package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.listing.ListingResponse;
import com.internlink.internlink_ai_service.service.ListingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<ListingResponse> browse() {
        return listingService.browseOpenListings();
    }

    @GetMapping("/{listingId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ListingResponse get(@PathVariable Long listingId) {
        return listingService.getListing(listingId);
    }
}
