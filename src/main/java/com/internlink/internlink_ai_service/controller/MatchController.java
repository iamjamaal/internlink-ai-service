package com.internlink.internlink_ai_service.controller;

import com.internlink.internlink_ai_service.dto.MatchRequestDto;
import com.internlink.internlink_ai_service.dto.MatchResultDto;
import com.internlink.internlink_ai_service.service.MatchingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/match")
public class MatchController {

    private final MatchingService matchingService;

    public MatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @PostMapping
    public List<MatchResultDto> getMatches(@RequestBody MatchRequestDto request) {
        return matchingService.match(request.getStudent(), request.getInternships());
    }
}