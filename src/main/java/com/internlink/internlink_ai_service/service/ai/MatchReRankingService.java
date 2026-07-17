package com.internlink.internlink_ai_service.service.ai;

import com.internlink.internlink_ai_service.dto.InternshipDto;
import com.internlink.internlink_ai_service.dto.MatchResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MatchReRankingService {

    private static final Logger log = LoggerFactory.getLogger(MatchReRankingService.class);

    private static final int MAX_CANDIDATES_TO_RERANK = 10;
    private static final double HEURISTIC_WEIGHT = 0.7;
    private static final double AI_FIT_WEIGHT = 0.3;

    private final AiDraftGenerator aiDraftGenerator;
    private final ObjectMapper objectMapper;

    public MatchReRankingService(AiDraftGenerator aiDraftGenerator, ObjectMapper objectMapper) {
        this.aiDraftGenerator = aiDraftGenerator;
        this.objectMapper = objectMapper;
    }

    public List<MatchResultDto> reRank(String personalEssay, String background, List<String> targetCompanies,
                                        List<MatchResultDto> heuristicResults, List<InternshipDto> internships) {
        if (heuristicResults.isEmpty() || !hasReRankingSignal(personalEssay, background, targetCompanies)) {
            return heuristicResults;
        }

        try {
            List<MatchResultDto> candidates = heuristicResults.stream()
                    .limit(MAX_CANDIDATES_TO_RERANK)
                    .toList();
            Map<Long, InternshipDto> internshipsById = internships.stream()
                    .collect(Collectors.toMap(InternshipDto::getId, i -> i, (a, b) -> a));

            String prompt = buildPrompt(personalEssay, background, targetCompanies, candidates, internshipsById);
            String responseText = aiDraftGenerator.generateDraft(prompt);
            Map<Long, Double> fitScores = parseFitScores(responseText);

            return blend(heuristicResults, fitScores);
        } catch (RuntimeException ex) {
            log.warn("AI match re-ranking unavailable, falling back to heuristic-only scores", ex);
            return heuristicResults;
        }
    }

    private boolean hasReRankingSignal(String personalEssay, String background, List<String> targetCompanies) {
        return StringUtils.hasText(personalEssay)
                || StringUtils.hasText(background)
                || (targetCompanies != null && !targetCompanies.isEmpty());
    }

    private String buildPrompt(String personalEssay, String background, List<String> targetCompanies,
                                List<MatchResultDto> candidates, Map<Long, InternshipDto> internshipsById) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("A student is being matched to internships. Score how well each internship below ")
                .append("aligns with the student's personal essay, academic background, and target companies ")
                .append("- signals that are separate from skills/location matching, which is already handled ")
                .append("elsewhere. Respond with ONLY a JSON array, no markdown fences, no explanation, in the ")
                .append("exact form [{\"internshipId\": <id>, \"fitScore\": <0-100>}].\n\n");

        prompt.append("Student background: ").append(StringUtils.hasText(background) ? background : "(none provided)").append("\n");
        prompt.append("Student personal essay: ").append(StringUtils.hasText(personalEssay) ? personalEssay : "(none provided)").append("\n");
        prompt.append("Student target companies: ")
                .append(targetCompanies == null || targetCompanies.isEmpty() ? "(none provided)" : String.join(", ", targetCompanies))
                .append("\n\n");

        prompt.append("Internships:\n");
        for (MatchResultDto candidate : candidates) {
            InternshipDto internship = internshipsById.get(candidate.getInternshipId());
            String industry = internship != null && internship.getIndustry() != null ? internship.getIndustry() : "unspecified";
            prompt.append("- internshipId=").append(candidate.getInternshipId())
                    .append(", title=\"").append(candidate.getTitle())
                    .append("\", company=\"").append(candidate.getCompanyName())
                    .append("\", industry=\"").append(industry).append("\"\n");
        }

        return prompt.toString();
    }

    private Map<Long, Double> parseFitScores(String responseText) {
        String json = extractJsonArray(responseText);
        JsonNode root = objectMapper.readTree(json);

        Map<Long, Double> fitScores = new HashMap<>();
        for (JsonNode entry : root) {
            long internshipId = entry.get("internshipId").asLong();
            double fitScore = entry.get("fitScore").asDouble();
            fitScores.put(internshipId, fitScore);
        }
        return fitScores;
    }

    private String extractJsonArray(String text) {
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new IllegalStateException("AI re-ranking response did not contain a JSON array: " + text);
        }
        return text.substring(start, end + 1);
    }

    private List<MatchResultDto> blend(List<MatchResultDto> heuristicResults, Map<Long, Double> fitScores) {
        for (MatchResultDto result : heuristicResults) {
            Double fitScore = fitScores.get(result.getInternshipId());
            if (fitScore != null) {
                double blended = (result.getMatchScore() * HEURISTIC_WEIGHT) + (fitScore * AI_FIT_WEIGHT);
                result.setMatchScore(Math.round(blended * 100.0) / 100.0);
            }
        }
        return heuristicResults.stream()
                .sorted(Comparator.comparingDouble(MatchResultDto::getMatchScore).reversed())
                .toList();
    }
}
