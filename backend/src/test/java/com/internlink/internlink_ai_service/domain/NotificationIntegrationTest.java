package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationIntegrationTest extends IntegrationTestBase {

    @Test
    void newStudentHasNoNotifications() throws Exception {
        String token = registerAndLoginStudent("nonotifs");

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonStudentCannotListStudentNotifications() throws Exception {
        String companyToken = registerAndLoginCompany("notastudentnotify");

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void directStatusUpdateNotifiesTheStudent() throws Exception {
        String employerToken = registerAndLoginCompany("directnotify");
        Long listingId = createListing(employerToken, "Direct Notify Intern", List.of());

        String studentToken = registerAndLoginStudent("directnotifyapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("APPLICATION_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].message").value(
                        org.hamcrest.Matchers.containsString("Direct Notify Intern")));
    }

    @Test
    void eachStageTransitionAndFinalAcceptanceNotifiesTheStudent() throws Exception {
        String employerToken = registerAndLoginCompany("stagenotify");
        Long listingId = createListing(employerToken, "Stage Notify Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String studentToken = registerAndLoginStudent("stagenotifyapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("STAGE_TRANSITION"))
                .andExpect(jsonPath("$[0].message").value(org.hamcrest.Matchers.containsString("Interview")));

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("APPLICATION_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].message").value(org.hamcrest.Matchers.containsString("accepted")));
    }

    @Test
    void rejectionNotifiesTheStudent() throws Exception {
        String employerToken = registerAndLoginCompany("rejectnotify");
        Long listingId = createListing(employerToken, "Reject Notify Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");

        String studentToken = registerAndLoginStudent("rejectnotifyapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "REJECT"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("APPLICATION_STATUS_CHANGED"))
                .andExpect(jsonPath("$[0].message").value(
                        org.hamcrest.Matchers.containsString("not selected to proceed")));
    }

    @Test
    void studentOnlySeesTheirOwnNotifications() throws Exception {
        String employerToken = registerAndLoginCompany("privatenotify");
        Long listingId = createListing(employerToken, "Private Notify Intern", List.of());

        String ownerToken = registerAndLoginStudent("privatenotifyowner");
        Long applicationId = apply(ownerToken, listingId);

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        String otherToken = registerAndLoginStudent("privatenotifyother");
        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
