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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UniversityPortalIntegrationTest extends IntegrationTestBase {

    @Test
    void universityCanRegisterLoginAndAccessOwnProfile() throws Exception {
        String token = registerAndLoginUniversity("techedu");

        mockMvc.perform(get("/api/universities/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("University techedu"));

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanBrowseAndAssociateWithAUniversity() throws Exception {
        registerAndLoginUniversity("browseedu");

        MvcResult listResult = mockMvc.perform(get("/api/universities")
                        .header("Authorization", "Bearer " + registerAndLoginStudent("browser")))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode universities = objectMapper.readTree(listResult.getResponse().getContentAsString());
        boolean found = false;
        Long universityId = null;
        for (JsonNode n : universities) {
            if (n.get("name").asString().equals("University browseedu")) {
                found = true;
                universityId = n.get("id").asLong();
            }
        }
        assertThat(found).isTrue();

        String studentToken = registerAndLoginStudent("associator");
        setStudentUniversity(studentToken, universityId);

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.universityId").value(universityId))
                .andExpect(jsonPath("$.universityName").value("University browseedu"));
    }

    @Test
    void dashboardShowsPlacementStatusPerStudent() throws Exception {
        String universityToken = registerAndLoginUniversity("placementedu");
        Long universityId = universityIdOf(universityToken);

        String employerToken = registerAndLoginCompany("placementhire");
        Long listingId = createListing(employerToken, "Placement Target", List.of());

        String studentA = registerAndLoginStudent("notstarted");
        setStudentUniversity(studentA, universityId);

        String studentB = registerAndLoginStudent("searching");
        setStudentUniversity(studentB, universityId);
        apply(studentB, listingId);

        String studentC = registerAndLoginStudent("placed");
        setStudentUniversity(studentC, universityId);
        Long applicationC = apply(studentC, listingId);
        mockMvc.perform(patch("/api/companies/applications/" + applicationC + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        MvcResult studentsResult = mockMvc.perform(get("/api/universities/students")
                        .header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode students = objectMapper.readTree(studentsResult.getResponse().getContentAsString());
        assertThat(students.size()).isEqualTo(3);
        Map<String, String> statusByEmailFragment = new java.util.HashMap<>();
        for (JsonNode n : students) {
            statusByEmailFragment.put(n.get("email").asString(), n.get("placementStatus").asString());
        }
        assertThat(statusByEmailFragment.keySet()).anyMatch(email -> email.contains("notstarted"));
        for (Map.Entry<String, String> entry : statusByEmailFragment.entrySet()) {
            if (entry.getKey().contains("notstarted")) assertThat(entry.getValue()).isEqualTo("NOT_STARTED");
            if (entry.getKey().contains("searching")) assertThat(entry.getValue()).isEqualTo("SEARCHING");
            if (entry.getKey().contains("placed")) assertThat(entry.getValue()).isEqualTo("PLACED");
        }

        mockMvc.perform(get("/api/universities/statistics")
                        .header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(3))
                .andExpect(jsonPath("$.notStartedCount").value(1))
                .andExpect(jsonPath("$.searchingCount").value(1))
                .andExpect(jsonPath("$.placedCount").value(1))
                .andExpect(jsonPath("$.totalApplications").value(2));

        mockMvc.perform(get("/api/universities/companies")
                        .header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Company placementhire"))
                .andExpect(jsonPath("$[0].applicationCount").value(2))
                .andExpect(jsonPath("$[0].acceptedCount").value(1));
    }

    @Test
    void universityDashboardIsIsolatedFromOtherUniversities() throws Exception {
        String universityAToken = registerAndLoginUniversity("isolatedA");
        Long universityAId = universityIdOf(universityAToken);
        String universityBToken = registerAndLoginUniversity("isolatedB");

        String studentA = registerAndLoginStudent("belongsA");
        setStudentUniversity(studentA, universityAId);

        mockMvc.perform(get("/api/universities/students")
                        .header("Authorization", "Bearer " + universityBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/universities/students")
                        .header("Authorization", "Bearer " + universityAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void companyEngagementAndStatisticsDoNotLeakAcrossUniversitiesForASharedCompany() throws Exception {
        String universityAToken = registerAndLoginUniversity("sharedA");
        Long universityAId = universityIdOf(universityAToken);
        String universityBToken = registerAndLoginUniversity("sharedB");
        Long universityBId = universityIdOf(universityBToken);

        String employerToken = registerAndLoginCompany("sharedhire");
        Long listingId = createListing(employerToken, "Shared Target", List.of());

        String studentA = registerAndLoginStudent("sharedstudentA");
        setStudentUniversity(studentA, universityAId);
        apply(studentA, listingId);

        String studentB = registerAndLoginStudent("sharedstudentB");
        setStudentUniversity(studentB, universityBId);
        apply(studentB, listingId);

        mockMvc.perform(get("/api/universities/companies")
                        .header("Authorization", "Bearer " + universityAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Company sharedhire"))
                .andExpect(jsonPath("$[0].applicationCount").value(1))
                .andExpect(jsonPath("$[0].acceptedCount").value(0));

        mockMvc.perform(get("/api/universities/statistics")
                        .header("Authorization", "Bearer " + universityAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(1));

        mockMvc.perform(get("/api/universities/companies")
                        .header("Authorization", "Bearer " + universityBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].applicationCount").value(1));
    }

    private Long universityIdOf(String universityToken) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/universities/me")
                        .header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
