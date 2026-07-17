package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SubscriptionIntegrationTest extends IntegrationTestBase {

    @Test
    void studentCanSubscribeToAPlanAndSeeItPersisted() throws Exception {
        String token = registerAndLoginStudent("subscriber");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "MONTHLY"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subscriptionPlan").value("MONTHLY"))
                .andExpect(jsonPath("$.subscriptionActive").value(true));

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subscriptionPlan").value("MONTHLY"))
                .andExpect(jsonPath("$.subscriptionActive").value(true));
    }

    @Test
    void subscribingWithPlanNoneIsRejected() throws Exception {
        String token = registerAndLoginStudent("noneplan");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "NONE"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonStudentCannotSubscribe() throws Exception {
        String companyToken = registerAndLoginCompany("notastudent");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + companyToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "MONTHLY"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void subscribingWithUnknownPlanValueIsRejected() throws Exception {
        String token = registerAndLoginStudent("badplanvalue");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"plan\":\"PLATINUM\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void subscribingWithMissingPlanIsRejected() throws Exception {
        String token = registerAndLoginStudent("missingplan");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptedApplicationPromptsSubscriptionUntilStudentSubscribes() throws Exception {
        String employerToken = registerAndLoginCompany("acceptprompt");
        Long listingId = createListing(employerToken, "Direct Accept Intern", List.of());

        String studentToken = registerAndLoginStudent("acceptpromptapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].promptSubscription").value(false));

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$[0].promptSubscription").value(true));

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "WEEKLY"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].promptSubscription").value(false));
    }

    @Test
    void acceptedAndUnsubscribedStudentIsBlockedFromNewApplicationsUntilTheySubscribe() throws Exception {
        String employerToken = registerAndLoginCompany("lockoutemployer");
        Long firstListingId = createListing(employerToken, "First Listing", List.of());
        Long secondListingId = createListing(employerToken, "Second Listing", List.of());

        String studentToken = registerAndLoginStudent("lockoutapplicant");
        Long applicationId = apply(studentToken, firstListingId);

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", secondListingId))))
                .andExpect(status().isPaymentRequired());

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "WEEKLY"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", secondListingId))))
                .andExpect(status().isCreated());
    }

    @Test
    void subscribingSetsAnExpiryConsistentWithThePlanDuration() throws Exception {
        String token = registerAndLoginStudent("expiryplan");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "WEEKLY"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subscriptionExpiresAt").exists());

        LocalDateTime expiresAt = jdbcTemplate.queryForObject(
                "SELECT subscription_expires_at FROM students WHERE full_name = ?",
                LocalDateTime.class, "Student expiryplan");
        LocalDateTime now = LocalDateTime.now();

        assertThat(expiresAt).isAfter(now.plusDays(6)).isBefore(now.plusDays(8));
    }

    @Test
    void expiredSubscriptionNoLongerCountsAsActiveAndReTriggersTheLockout() throws Exception {
        String employerToken = registerAndLoginCompany("expiredlockoutemployer");
        Long firstListingId = createListing(employerToken, "First Listing", List.of());
        Long secondListingId = createListing(employerToken, "Second Listing", List.of());

        String studentToken = registerAndLoginStudent("expiredlockoutapplicant");
        Long applicationId = apply(studentToken, firstListingId);

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "WEEKLY"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", secondListingId))))
                .andExpect(status().isCreated());

        jdbcTemplate.update("UPDATE students SET subscription_expires_at = ? WHERE full_name = ?",
                LocalDateTime.now().minusDays(1), "Student expiredlockoutapplicant");

        Long thirdListingId = createListing(employerToken, "Third Listing", List.of());
        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", thirdListingId))))
                .andExpect(status().isPaymentRequired());
    }

    @Test
    void reSubscribingResetsTheExpiryForward() throws Exception {
        String token = registerAndLoginStudent("resubscribe");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "WEEKLY"))))
                .andExpect(status().isOk());

        jdbcTemplate.update("UPDATE students SET subscription_expires_at = ? WHERE full_name = ?",
                LocalDateTime.now().plusDays(1), "Student resubscribe");

        mockMvc.perform(post("/api/students/me/subscription")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("plan", "YEARLY"))))
                .andExpect(status().isOk());

        LocalDateTime expiresAt = jdbcTemplate.queryForObject(
                "SELECT subscription_expires_at FROM students WHERE full_name = ?",
                LocalDateTime.class, "Student resubscribe");

        assertThat(expiresAt).isAfter(LocalDateTime.now().plusDays(300));
    }

    @Test
    void acceptanceViaMultiStagePipelineAlsoTriggersTheLockout() throws Exception {
        String employerToken = registerAndLoginCompany("pipelinelockout");
        Long pipelineListingId = createListing(employerToken, "Single Stage Pipeline", List.of());
        addStage(employerToken, pipelineListingId, "Final Review", "FORM_REVIEW");
        Long otherListingId = createListing(employerToken, "Other Listing", List.of());

        String studentToken = registerAndLoginStudent("pipelinelockoutapplicant");
        Long applicationId = apply(studentToken, pipelineListingId);

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", otherListingId))))
                .andExpect(status().isPaymentRequired());
    }
}
