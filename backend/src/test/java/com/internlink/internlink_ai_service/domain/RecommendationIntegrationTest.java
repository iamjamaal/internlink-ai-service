package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecommendationIntegrationTest extends IntegrationTestBase {

    @Test
    void freshStudentWithEmptyProfileGetsRecommendationsWithoutError() throws Exception {
        String employerToken = registerAndLoginCompany("recempty");
        Long listingId = createListing(employerToken, "Any Intern Role", List.of("Java"));

        String studentToken = registerAndLoginStudent("recemptystudent");

        MvcResult result = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode entry = findByInternshipId(result, listingId);
        assertThat(entry).isNotNull();
        assertThat(entry.get("title").asString()).isEqualTo("Any Intern Role");
    }

    @Test
    void recommendationsExcludeClosedListings() throws Exception {
        String employerToken = registerAndLoginCompany("recclosed");
        Long openId = createListing(employerToken, "Open Role", List.of());
        Long closedId = createListing(employerToken, "Closed Role", List.of());
        mockMvc.perform(post("/api/companies/listings/" + closedId + "/close")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk());

        String studentToken = registerAndLoginStudent("recclosedstudent");

        MvcResult result = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode recommendations = objectMapper.readTree(result.getResponse().getContentAsString());
        List<Long> ids = new java.util.ArrayList<>();
        for (JsonNode n : recommendations) {
            ids.add(n.get("internshipId").asLong());
        }
        assertThat(ids).contains(openId);
        assertThat(ids).doesNotContain(closedId);
    }

    @Test
    void recommendationsReflectProfileUpdatesDynamically() throws Exception {
        String employerToken = registerAndLoginCompany("recdynamic");
        Long listingId = createListing(employerToken, "Java Role", List.of("Java"));

        String studentToken = registerAndLoginStudent("recdynamicstudent");

        MvcResult before = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(findByInternshipId(before, listingId).get("matchScore").asDouble()).isEqualTo(17.5);

        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("skills", List.of("Java")))))
                .andExpect(status().isOk());

        MvcResult after = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(findByInternshipId(after, listingId).get("matchScore").asDouble()).isEqualTo(67.5);
    }

    @Test
    void recommendationsStillWorkWhenStudentHasEssayBackgroundAndTargetCompaniesButAiIsUnconfigured() throws Exception {
        String employerToken = registerAndLoginCompany("recairerank");
        Long listingId = createListing(employerToken, "AI Rerank Role", List.of("Java"));

        String studentToken = registerAndLoginStudent("recairerankstudent");
        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "skills", List.of("Java"),
                                "background", "Computer science undergrad interested in climate tech",
                                "personalEssay", "I want to build software that reduces carbon emissions",
                                "targetCompanies", List.of("Acme Corp")))))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(findByInternshipId(result, listingId).get("matchScore").asDouble()).isEqualTo(67.5);
    }

    @Test
    void recommendationsExcludeListingsFromSuspendedCompanies() throws Exception {
        String employerToken = registerAndLoginCompany("recsuspended");
        Long listingId = createListing(employerToken, "Suspended Co Role", List.of());

        Long companyId = jdbcTemplate.queryForObject(
                "SELECT id FROM companies WHERE company_name = ?", Long.class, "Company recsuspended");
        mockMvc.perform(post("/api/admin/companies/" + companyId + "/suspend")
                        .header("Authorization", "Bearer " + loginAsAdmin()))
                .andExpect(status().isOk());

        String studentToken = registerAndLoginStudent("recsuspendedstudent");

        MvcResult result = mockMvc.perform(get("/api/students/recommendations")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(findByInternshipId(result, listingId)).isNull();
    }

    private String loginAsAdmin() throws Exception {
        String response = mockMvc.perform(post("/api/auth/admins/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@internlink.local", "password", "ChangeMeNow123!"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asString();
    }

    private JsonNode findByInternshipId(MvcResult result, Long internshipId) throws Exception {
        JsonNode recommendations = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode n : recommendations) {
            if (n.get("internshipId").asLong() == internshipId) {
                return n;
            }
        }
        return null;
    }
}
