package com.internlink.internlink_ai_service.service.ai;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiDraftGeneratorTest {

    @Test
    void extractsTextFromARepresentativeGeminiResponse() {
        Map<String, Object> response = Map.of(
                "candidates", List.of(
                        Map.of("content", Map.of(
                                "parts", List.of(Map.of("text", "Dear Hiring Manager, ..."))))));

        String text = GeminiDraftGenerator.extractText(response);

        assertThat(text).isEqualTo("Dear Hiring Manager, ...");
    }

    @Test
    void emptyCandidatesListIsReportedAsBadGateway() {
        Map<String, Object> response = Map.of("candidates", List.of());

        assertThatThrownBy(() -> GeminiDraftGenerator.extractText(response))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("unexpected response");
    }

    @Test
    void missingCandidatesKeyIsReportedAsBadGateway() {
        Map<String, Object> response = Map.of("promptFeedback", Map.of("blockReason", "SAFETY"));

        assertThatThrownBy(() -> GeminiDraftGenerator.extractText(response))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("unexpected response");
    }
}
