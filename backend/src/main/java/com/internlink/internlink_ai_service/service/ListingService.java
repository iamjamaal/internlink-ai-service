package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.listing.CreateListingRequest;
import com.internlink.internlink_ai_service.dto.listing.ListingResponse;
import com.internlink.internlink_ai_service.dto.listing.UpdateListingRequest;
import com.internlink.internlink_ai_service.entity.Company;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.enums.ListingStatus;
import com.internlink.internlink_ai_service.repository.CompanyRepository;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListingService {

    private final ListingRepository listingRepository;
    private final CompanyRepository companyRepository;

    public ListingService(ListingRepository listingRepository, CompanyRepository companyRepository) {
        this.listingRepository = listingRepository;
        this.companyRepository = companyRepository;
    }

    @Transactional
    public ListingResponse createListing(Long companyId, CreateListingRequest request) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));

        if (!company.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Company must verify its email before posting a listing");
        }

        Listing listing = new Listing();
        listing.setCompany(company);
        applyFields(listing, request.getTitle(), request.getDescription(), request.getDuration(),
                request.getLocation(), request.isRemote(), request.getIndustry(), request.getDeadline(),
                request.getAllowance(), request.getRequiredSkills());

        listing = listingRepository.save(listing);
        return new ListingResponse(listing);
    }

    public List<ListingResponse> getOwnListings(Long companyId) {
        return listingRepository.findByCompanyId(companyId).stream()
                .map(ListingResponse::new)
                .toList();
    }

    public ListingResponse getOwnListing(Long companyId, Long listingId) {
        Listing listing = findOwnedListingOrThrow(companyId, listingId);
        return new ListingResponse(listing);
    }

    @Transactional
    public ListingResponse updateListing(Long companyId, Long listingId, UpdateListingRequest request) {
        Listing listing = findOwnedListingOrThrow(companyId, listingId);

        if (request.getTitle() != null) listing.setTitle(request.getTitle());
        if (request.getDescription() != null) listing.setDescription(request.getDescription());
        if (request.getDuration() != null) listing.setDuration(request.getDuration());
        if (request.getLocation() != null) listing.setLocation(request.getLocation());
        if (request.getRemote() != null) listing.setRemote(request.getRemote());
        if (request.getIndustry() != null) listing.setIndustry(request.getIndustry());
        if (request.getDeadline() != null) listing.setDeadline(request.getDeadline());
        if (request.getAllowance() != null) listing.setAllowance(request.getAllowance());
        if (request.getRequiredSkills() != null) listing.setRequiredSkills(request.getRequiredSkills());

        return new ListingResponse(listing);
    }

    @Transactional
    public ListingResponse closeListing(Long companyId, Long listingId) {
        Listing listing = findOwnedListingOrThrow(companyId, listingId);
        listing.setStatus(ListingStatus.CLOSED);
        return new ListingResponse(listing);
    }

    public List<ListingResponse> browseOpenListings() {
        return listingRepository.findByStatusAndCompany_SuspendedFalse(ListingStatus.OPEN).stream()
                .map(ListingResponse::new)
                .toList();
    }

    public ListingResponse getListing(Long listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (listing.getCompany().isSuspended()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        return new ListingResponse(listing);
    }

    private Listing findOwnedListingOrThrow(Long companyId, Long listingId) {
        return listingRepository.findByIdAndCompanyId(listingId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
    }

    private void applyFields(Listing listing, String title, String description, String duration,
                              String location, boolean remote, String industry, java.time.LocalDate deadline,
                              String allowance, List<String> requiredSkills) {
        listing.setTitle(title);
        listing.setDescription(description);
        listing.setDuration(duration);
        listing.setLocation(location);
        listing.setRemote(remote);
        listing.setIndustry(industry);
        listing.setDeadline(deadline);
        listing.setAllowance(allowance);
        if (requiredSkills != null) {
            listing.setRequiredSkills(requiredSkills);
        }
    }
}
