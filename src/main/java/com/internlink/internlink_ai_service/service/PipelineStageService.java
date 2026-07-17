package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.stage.CreateStageRequest;
import com.internlink.internlink_ai_service.dto.stage.StageResponse;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.PipelineStage;
import com.internlink.internlink_ai_service.entity.enums.StageType;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import com.internlink.internlink_ai_service.repository.PipelineStageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PipelineStageService {

    private final PipelineStageRepository pipelineStageRepository;
    private final ListingRepository listingRepository;

    public PipelineStageService(PipelineStageRepository pipelineStageRepository, ListingRepository listingRepository) {
        this.pipelineStageRepository = pipelineStageRepository;
        this.listingRepository = listingRepository;
    }

    @Transactional
    public StageResponse addStage(Long companyId, Long listingId, CreateStageRequest request) {
        Listing listing = listingRepository.findByIdAndCompanyId(listingId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        StageType type = parseType(request.getType());

        List<PipelineStage> existing = pipelineStageRepository.findByListingIdOrderByStageOrderAsc(listingId);
        int nextOrder = existing.isEmpty() ? 1 : existing.get(existing.size() - 1).getStageOrder() + 1;

        PipelineStage stage = new PipelineStage();
        stage.setListing(listing);
        stage.setName(request.getName());
        stage.setType(type);
        stage.setStageOrder(nextOrder);
        stage = pipelineStageRepository.save(stage);

        if (!listing.isMultiStage()) {
            listing.setMultiStage(true);
        }

        return new StageResponse(stage);
    }

    public List<StageResponse> getStages(Long companyId, Long listingId) {
        listingRepository.findByIdAndCompanyId(listingId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        return pipelineStageRepository.findByListingIdOrderByStageOrderAsc(listingId).stream()
                .map(StageResponse::new)
                .toList();
    }

    private StageType parseType(String type) {
        try {
            return StageType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stage type: " + type);
        }
    }
}
