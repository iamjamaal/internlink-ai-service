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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DomainFlowIntegrationTest extends IntegrationTestBase {

    @Test
    void employerCanManageOwnListingLifecycle() throws Exception {
        String employerToken = registerAndLoginCompany("owner");

        MvcResult createResult = mockMvc.perform(post("/api/companies/listings")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Backend Intern",
                                "location", "Accra",
                                "deadline", "2026-09-01",
                                "requiredSkills", List.of("Java")))))
                .andExpect(status().isCreated())
                .andReturn();
        Long listingId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/companies/listings/" + listingId)
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Backend Intern"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.requiredSkills[0]").value("Java"))
                .andExpect(jsonPath("$.deadline").value("2026-09-01"));

        mockMvc.perform(put("/api/companies/listings/" + listingId)
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Backend Intern (Updated)"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Backend Intern (Updated)"));

        mockMvc.perform(post("/api/companies/listings/" + listingId + "/close")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void employerCannotAccessAnotherEmployersListing() throws Exception {
        String ownerToken = registerAndLoginCompany("crossowner");
        String intruderToken = registerAndLoginCompany("crossintruder");
        Long listingId = createListing(ownerToken, "Data Intern", List.of());

        mockMvc.perform(get("/api/companies/listings/" + listingId)
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/companies/listings/" + listingId)
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Hijacked"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/companies/listings/" + listingId + "/close")
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentBrowsesOnlyOpenListings() throws Exception {
        String employerToken = registerAndLoginCompany("browse");
        Long openListingId = createListing(employerToken, "Open Listing", List.of());
        Long closedListingId = createListing(employerToken, "Closed Listing", List.of());
        mockMvc.perform(post("/api/companies/listings/" + closedListingId + "/close")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk());

        String studentToken = registerAndLoginStudent("browser");

        MvcResult result = mockMvc.perform(get("/api/listings")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode listings = objectMapper.readTree(result.getResponse().getContentAsString());
        List<Long> ids = new java.util.ArrayList<>();
        for (JsonNode n : listings) {
            ids.add(n.get("id").asLong());
        }
        assertThat(ids).contains(openListingId);
        assertThat(ids).doesNotContain(closedListingId);
    }

    @Test
    void studentCanApplyAndEmployerCanReviewAndDecide() throws Exception {
        String employerToken = registerAndLoginCompany("hire");
        Long listingId = createListing(employerToken, "Apply Target", List.of());
        String studentToken = registerAndLoginStudent("applicant");

        MvcResult applyResult = mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andReturn();

        Long applicationId = objectMapper.readTree(applyResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].listingId").value(listingId));

        mockMvc.perform(get("/api/companies/listings/" + listingId + "/applications")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(applicationId))
                .andExpect(jsonPath("$[0].status").value("APPLIED"));

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }

    @Test
    void employerCannotSetApplicationStatusToSomethingOtherThanAcceptedOrRejected() throws Exception {
        String employerToken = registerAndLoginCompany("badstatus");
        Long listingId = createListing(employerToken, "Bad Status Target", List.of());
        String studentToken = registerAndLoginStudent("badstatusapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "APPLIED"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void employerCannotReviewOrDecideOnAnotherEmployersApplications() throws Exception {
        String ownerToken = registerAndLoginCompany("appowner");
        String intruderToken = registerAndLoginCompany("appintruder");
        Long listingId = createListing(ownerToken, "Isolated Listing", List.of());
        String studentToken = registerAndLoginStudent("isolatedapplicant");

        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(get("/api/companies/listings/" + listingId + "/applications")
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void applyingToClosedListingIsRejected() throws Exception {
        String employerToken = registerAndLoginCompany("closedhire");
        Long listingId = createListing(employerToken, "Soon Closed", List.of());
        mockMvc.perform(post("/api/companies/listings/" + listingId + "/close")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk());

        String studentToken = registerAndLoginStudent("closedapplicant");
        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isConflict());
    }

    @Test
    void studentIsBlockedAfterExhaustingFreeApplications() throws Exception {
        String employerToken = registerAndLoginCompany("quota");
        String studentToken = registerAndLoginStudent("quotastudent");

        for (int i = 0; i < 3; i++) {
            Long listingId = createListing(employerToken, "Quota Listing " + i, List.of());
            mockMvc.perform(post("/api/students/applications")
                            .header("Authorization", "Bearer " + studentToken)
                            .contentType(APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                    .andExpect(status().isCreated());
        }

        Long fourthListingId = createListing(employerToken, "Quota Listing 3", List.of());
        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", fourthListingId))))
                .andExpect(status().isPaymentRequired());
    }

    @Test
    void studentCanBookmarkAndUnbookmarkListings() throws Exception {
        String employerToken = registerAndLoginCompany("bookmarkhire");
        Long listingId = createListing(employerToken, "Bookmark Target", List.of());
        String studentToken = registerAndLoginStudent("bookmarker");

        mockMvc.perform(post("/api/students/bookmarks")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.listingId").value(listingId));

        mockMvc.perform(post("/api/students/bookmarks")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/students/bookmarks")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].listingId").value(listingId));

        mockMvc.perform(delete("/api/students/bookmarks/" + listingId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/students/bookmarks/" + listingId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());
    }
}
