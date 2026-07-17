package com.internlink.internlink_ai_service.service.ai;

import com.internlink.internlink_ai_service.dto.InternshipDto;
import com.internlink.internlink_ai_service.dto.MatchResultDto;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MatchReRankingServiceTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Test
    void blendsAiFitScoreIntoHeuristicScoreAndResorts() {
        AiDraftGenerator stubGenerator = prompt ->
                "[{\"internshipId\": 1, \"fitScore\": 100}, {\"internshipId\": 2, \"fitScore\": 0}]";
        MatchReRankingService service = new MatchReRankingService(stubGenerator, objectMapper);

        List<MatchResultDto> heuristicResults = List.of(
                result(2L, "Low Fit Role", 80.0),
                result(1L, "High Fit Role", 60.0));
        List<InternshipDto> internships = List.of(internship(1L), internship(2L));

        List<MatchResultDto> reRanked = service.reRank(
                "I love working on climate tech", null, List.of("Acme Corp"),
                heuristicResults, internships);

        assertThat(reRanked).extracting(MatchResultDto::getInternshipId).containsExactly(1L, 2L);
        assertThat(reRanked.get(0).getMatchScore()).isEqualTo(72.0);
        assertThat(reRanked.get(1).getMatchScore()).isEqualTo(56.0);
    }

    @Test
    void skipsReRankingWhenStudentHasNoEssayBackgroundOrTargetCompanies() {
        AiDraftGenerator failingGenerator = prompt -> {
            throw new AssertionError("should not be called when there's no re-ranking signal");
        };
        MatchReRankingService service = new MatchReRankingService(failingGenerator, objectMapper);

        List<MatchResultDto> heuristicResults = List.of(result(1L, "Role", 50.0));

        List<MatchResultDto> result = service.reRank(null, null, List.of(), heuristicResults, List.of(internship(1L)));

        assertThat(result).isEqualTo(heuristicResults);
    }

    @Test
    void fallsBackToHeuristicResultsWhenAiProviderFails() {
        AiDraftGenerator failingGenerator = prompt -> {
            throw new IllegalStateException("provider unavailable");
        };
        MatchReRankingService service = new MatchReRankingService(failingGenerator, objectMapper);

        List<MatchResultDto> heuristicResults = List.of(result(1L, "Role", 50.0));

        List<MatchResultDto> result = service.reRank(
                "essay", null, List.of(), heuristicResults, List.of(internship(1L)));

        assertThat(result).isEqualTo(heuristicResults);
    }

    @Test
    void fallsBackToHeuristicResultsWhenAiResponseIsNotParseableJson() {
        AiDraftGenerator garbageGenerator = prompt -> "not json at all";
        MatchReRankingService service = new MatchReRankingService(garbageGenerator, objectMapper);

        List<MatchResultDto> heuristicResults = List.of(result(1L, "Role", 50.0));

        List<MatchResultDto> result = service.reRank(
                "essay", null, List.of(), heuristicResults, List.of(internship(1L)));

        assertThat(result).isEqualTo(heuristicResults);
    }

    private MatchResultDto result(Long internshipId, String title, double score) {
        MatchResultDto dto = new MatchResultDto();
        dto.setInternshipId(internshipId);
        dto.setTitle(title);
        dto.setCompanyName("Some Co");
        dto.setMatchScore(score);
        return dto;
    }

    private InternshipDto internship(Long id) {
        InternshipDto dto = new InternshipDto();
        dto.setId(id);
        dto.setTitle("Role " + id);
        dto.setCompanyName("Some Co");
        dto.setIndustry("Tech");
        return dto;
    }
}
