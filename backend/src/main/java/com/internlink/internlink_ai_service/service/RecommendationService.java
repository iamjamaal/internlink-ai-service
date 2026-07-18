package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.InternshipDto;
import com.internlink.internlink_ai_service.dto.MatchResultDto;
import com.internlink.internlink_ai_service.dto.StudentProfileDto;
import com.internlink.internlink_ai_service.entity.Listing;
import com.internlink.internlink_ai_service.entity.Student;
import com.internlink.internlink_ai_service.entity.enums.ListingStatus;
import com.internlink.internlink_ai_service.repository.ListingRepository;
import com.internlink.internlink_ai_service.repository.StudentRepository;
import com.internlink.internlink_ai_service.service.ai.MatchReRankingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private final StudentRepository studentRepository;
    private final ListingRepository listingRepository;
    private final MatchingService matchingService;
    private final MatchReRankingService matchReRankingService;

    public RecommendationService(StudentRepository studentRepository,
                                  ListingRepository listingRepository,
                                  MatchingService matchingService,
                                  MatchReRankingService matchReRankingService) {
        this.studentRepository = studentRepository;
        this.listingRepository = listingRepository;
        this.matchingService = matchingService;
        this.matchReRankingService = matchReRankingService;
    }

    public List<MatchResultDto> getRecommendationsForStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        List<InternshipDto> openInternships = listingRepository.findByStatusAndCompany_SuspendedFalse(ListingStatus.OPEN).stream()
                .map(this::toInternshipDto)
                .toList();

        List<MatchResultDto> heuristicResults = matchingService.match(toProfileDto(student), openInternships);

        return matchReRankingService.reRank(student.getPersonalEssay(), student.getBackground(),
                student.getTargetCompanies(), heuristicResults, openInternships);
    }

    private StudentProfileDto toProfileDto(Student student) {
        StudentProfileDto dto = new StudentProfileDto();
        dto.setProgram(student.getProgram());
        dto.setSkills(new ArrayList<>(student.getSkills()));
        dto.setCareerInterests(new ArrayList<>(student.getCareerInterests()));
        dto.setPreferredLocation(student.getPreferredLocation());
        dto.setWillingToRelocate(student.isWillingToRelocate());
        return dto;
    }

    private InternshipDto toInternshipDto(Listing listing) {
        InternshipDto dto = new InternshipDto();
        dto.setId(listing.getId());
        dto.setTitle(listing.getTitle());
        dto.setCompanyName(listing.getCompany().getCompanyName());
        dto.setLocation(listing.getLocation());
        dto.setRequiredSkills(new ArrayList<>(listing.getRequiredSkills()));
        dto.setIndustry(listing.getIndustry());
        dto.setRemote(listing.isRemote());
        return dto;
    }
}
