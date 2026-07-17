package com.internlink.internlink_ai_service.service;

import com.internlink.internlink_ai_service.dto.InternshipDto;
import com.internlink.internlink_ai_service.dto.MatchResultDto;
import com.internlink.internlink_ai_service.dto.StudentProfileDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class MatchingService {

    public List<MatchResultDto> match(StudentProfileDto student, List<InternshipDto> internships) {
        List<MatchResultDto> results = new ArrayList<>();

        for (InternshipDto internship : internships) {
            double skillScore = scoreSkills(student.getSkills(), internship.getRequiredSkills());
            double locationScore = scoreLocation(student, internship);
            double interestScore = scoreInterests(student.getCareerInterests(), internship.getIndustry());

            double finalScore = (skillScore * 0.5) + (locationScore * 0.25) + (interestScore * 0.25);

            MatchResultDto result = new MatchResultDto();
            result.setInternshipId(internship.getId());
            result.setTitle(internship.getTitle());
            result.setCompanyName(internship.getCompanyName());
            result.setMatchScore(Math.round(finalScore * 100.0) / 100.0);
            results.add(result);
        }

        results.sort((a, b) -> Double.compare(b.getMatchScore(), a.getMatchScore()));
        return results;
    }

    private double scoreSkills(List<String> studentSkills, List<String> requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) return 50;
        if (studentSkills == null || studentSkills.isEmpty()) return 0;
        long matches = requiredSkills.stream()
                .filter(rs -> studentSkills.stream().anyMatch(ss -> ss.equalsIgnoreCase(rs)))
                .count();
        return (matches / (double) requiredSkills.size()) * 100;
    }

    private double scoreLocation(StudentProfileDto student, InternshipDto internship) {
        if (internship.isRemote()) return 100;
        if (student.getPreferredLocation() != null && internship.getLocation() != null &&
                student.getPreferredLocation().equalsIgnoreCase(internship.getLocation())) return 100;
        if (Boolean.TRUE.equals(student.getWillingToRelocate())) return 60;
        return 20;
    }

    private double scoreInterests(List<String> interests, String industry) {
        if (interests == null || interests.isEmpty() || industry == null) return 50;
        boolean match = interests.stream().anyMatch(i -> i.equalsIgnoreCase(industry));
        return match ? 100 : 30;
    }
}