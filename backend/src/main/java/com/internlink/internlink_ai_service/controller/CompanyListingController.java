package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.listing.CreateListingRequest;
import com.internlink.internlink_ai_service.dto.listing.ListingResponse;
import com.internlink.internlink_ai_service.dto.listing.UpdateListingRequest;
import com.internlink.internlink_ai_service.security.AuthenticatedAccount;
import com.internlink.internlink_ai_service.service.ListingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies/listings")
public class CompanyListingController {

    private final ListingService listingService;

    public CompanyListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    @PostMapping
    @PreAuthorize("hasRole('EMPLOYER')")
    public ResponseEntity<ListingResponse> create(@AuthenticationPrincipal AuthenticatedAccount account,
                                                   @Valid @RequestBody CreateListingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listingService.createListing(account.id(), request));
    }

    @GetMapping
    @PreAuthorize("hasRole('EMPLOYER')")
    public List<ListingResponse> listOwn(@AuthenticationPrincipal AuthenticatedAccount account) {
        return listingService.getOwnListings(account.id());
    }

    @GetMapping("/{listingId}")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ListingResponse getOwn(@AuthenticationPrincipal AuthenticatedAccount account,
                                   @PathVariable Long listingId) {
        return listingService.getOwnListing(account.id(), listingId);
    }

    @PutMapping("/{listingId}")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ListingResponse update(@AuthenticationPrincipal AuthenticatedAccount account,
                                   @PathVariable Long listingId,
                                   @RequestBody UpdateListingRequest request) {
        return listingService.updateListing(account.id(), listingId, request);
    }

    @PostMapping("/{listingId}/close")
    @PreAuthorize("hasRole('EMPLOYER')")
    public ListingResponse close(@AuthenticationPrincipal AuthenticatedAccount account,
                                  @PathVariable Long listingId) {
        return listingService.closeListing(account.id(), listingId);
    }
}
