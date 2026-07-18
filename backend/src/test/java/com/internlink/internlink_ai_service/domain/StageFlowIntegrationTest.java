package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StageFlowIntegrationTest extends IntegrationTestBase {

    @Test
    void applicationProgressesThroughAllStagesToAccepted() throws Exception {
        String employerToken = registerAndLoginCompany("pipeline");
        Long listingId = createListing(employerToken, "Multi-Stage Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");
        addStage(employerToken, listingId, "Interview", "INTERVIEW");
        addStage(employerToken, listingId, "Manager Session", "MANAGER_SESSION");

        String studentToken = registerAndLoginStudent("pipelineapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("UNDER_REVIEW"));

        mockMvc.perform(get("/api/students/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].stageName").value("Form Review"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].stageName").value("Interview"))
                .andExpect(jsonPath("$[1].status").value("PENDING"));

        mockMvc.perform(put("/api/companies/applications/" + applicationId + "/stages/current/interview-link")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "interviewLink", "https://zoom.us/j/123456",
                                "interviewLinkExpiresAt", "2026-09-10T10:00:00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewLink").value("https://zoom.us/j/123456"))
                .andExpect(jsonPath("$.interviewLinkExpiresAt").value("2026-09-10T10:00:00"));

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("UNDER_REVIEW"));

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectingAStageStopsThePipeline() throws Exception {
        String employerToken = registerAndLoginCompany("rejectpipeline");
        Long listingId = createListing(employerToken, "Reject Path Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String studentToken = registerAndLoginStudent("rejectapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "REJECT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("REJECTED"));

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void interviewLinkCannotBeSetOnNonInterviewStage() throws Exception {
        String employerToken = registerAndLoginCompany("badinterview");
        Long listingId = createListing(employerToken, "Form Only Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");

        String studentToken = registerAndLoginStudent("badinterviewapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(put("/api/companies/applications/" + applicationId + "/stages/current/interview-link")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("interviewLink", "https://zoom.us/j/999"))))
                .andExpect(status().isConflict());
    }

    @Test
    void settingAnInterviewLinkNotifiesTheStudent() throws Exception {
        String employerToken = registerAndLoginCompany("interviewnotify");
        Long listingId = createListing(employerToken, "Interview Notify Intern", List.of());
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String studentToken = registerAndLoginStudent("interviewnotifyapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(put("/api/companies/applications/" + applicationId + "/stages/current/interview-link")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "interviewLink", "https://zoom.us/j/123456",
                                "interviewLinkExpiresAt", "2026-09-10T10:00:00"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("INTERVIEW_SCHEDULED"));
    }

    @Test
    void expiredInterviewLinkBlocksApprovalButNotRejection() throws Exception {
        String employerToken = registerAndLoginCompany("expiredinterview");
        Long listingId = createListing(employerToken, "Expired Interview Intern", List.of());
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String studentToken = registerAndLoginStudent("expiredinterviewapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(put("/api/companies/applications/" + applicationId + "/stages/current/interview-link")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "interviewLink", "https://zoom.us/j/999",
                                "interviewLinkExpiresAt", "2026-09-10T10:00:00"))))
                .andExpect(status().isOk());

        jdbcTemplate.update(
                "UPDATE application_stage_progress SET interview_link_expires_at = ? WHERE application_id = ?",
                java.time.LocalDateTime.now().minusDays(1), applicationId);

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "REJECT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void applicationFiledBeforeStagesExistedRemainsDirectlyActionable() throws Exception {
        String employerToken = registerAndLoginCompany("lateadopter");
        Long listingId = createListing(employerToken, "Late Pipeline Intern", List.of());

        String studentToken = registerAndLoginStudent("earlyapplicant");
        Long applicationId = apply(studentToken, listingId);

        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");

        mockMvc.perform(patch("/api/companies/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void studentCannotViewAnotherStudentsApplicationStages() throws Exception {
        String employerToken = registerAndLoginCompany("stageprivacy");
        Long listingId = createListing(employerToken, "Privacy Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");

        String ownerStudentToken = registerAndLoginStudent("stageprivacyowner");
        Long applicationId = apply(ownerStudentToken, listingId);

        String otherStudentToken = registerAndLoginStudent("stageprivacyintruder");
        mockMvc.perform(get("/api/students/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + otherStudentToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherEmployerCannotConfigureOrDecideOnStages() throws Exception {
        String ownerToken = registerAndLoginCompany("stageowner");
        String intruderToken = registerAndLoginCompany("stageintruder");
        Long listingId = createListing(ownerToken, "Isolated Pipeline Intern", List.of());
        addStage(ownerToken, listingId, "Form Review", "FORM_REVIEW");

        mockMvc.perform(post("/api/companies/listings/" + listingId + "/stages")
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Hijack", "type", "FORM_REVIEW"))))
                .andExpect(status().isNotFound());

        String studentToken = registerAndLoginStudent("isolatedstageapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/companies/applications/" + applicationId + "/stages/current/decision")
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "APPROVE"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCanSubmitAMeetingLinkForAnInterviewStageAndTheEmployerSeesIt() throws Exception {
        String employerToken = registerAndLoginCompany("studentmeetinglink");
        Long listingId = createListing(employerToken, "Student Meeting Link Intern", List.of());
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String studentToken = registerAndLoginStudent("studentmeetinglinkapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(put("/api/students/applications/" + applicationId + "/stages/current/meeting-link")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("meetingLink", "https://meet.google.com/abc-defg-hij"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentMeetingLink").value("https://meet.google.com/abc-defg-hij"));

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/stages")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentMeetingLink").value("https://meet.google.com/abc-defg-hij"));
    }

    @Test
    void studentCannotSubmitAMeetingLinkOnANonInterviewStage() throws Exception {
        String employerToken = registerAndLoginCompany("badstudentmeetinglink");
        Long listingId = createListing(employerToken, "Form Only Meeting Link Intern", List.of());
        addStage(employerToken, listingId, "Form Review", "FORM_REVIEW");

        String studentToken = registerAndLoginStudent("badstudentmeetinglinkapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(put("/api/students/applications/" + applicationId + "/stages/current/meeting-link")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("meetingLink", "https://meet.google.com/xyz"))))
                .andExpect(status().isConflict());
    }

    @Test
    void studentCannotSubmitAMeetingLinkOnAnotherStudentsApplication() throws Exception {
        String employerToken = registerAndLoginCompany("intrudermeetinglink");
        Long listingId = createListing(employerToken, "Intruder Meeting Link Intern", List.of());
        addStage(employerToken, listingId, "Interview", "INTERVIEW");

        String ownerToken = registerAndLoginStudent("intrudermeetinglinkowner");
        Long applicationId = apply(ownerToken, listingId);

        String intruderToken = registerAndLoginStudent("intrudermeetinglinkintruder");
        mockMvc.perform(put("/api/students/applications/" + applicationId + "/stages/current/meeting-link")
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("meetingLink", "https://meet.google.com/hijack"))))
                .andExpect(status().isNotFound());
    }
}
