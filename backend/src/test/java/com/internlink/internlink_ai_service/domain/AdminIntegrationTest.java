package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminIntegrationTest extends IntegrationTestBase {

    private static final String ADMIN_EMAIL = "admin@internlink.local";
    private static final String ADMIN_PASSWORD = "ChangeMeNow123!";

    @Test
    void seededAdminCanLoginAndAccessTheDashboard() throws Exception {
        String token = loginAsAdmin();

        mockMvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").exists());
    }

    @Test
    void nonAdminRolesCannotAccessTheAdminDashboard() throws Exception {
        String studentToken = registerAndLoginStudent("nonadminstudent");
        String companyToken = registerAndLoginCompany("nonadmincompany");
        String universityToken = registerAndLoginUniversity("nonadminuniversity");

        mockMvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + companyToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/metrics").header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanSuspendAStudentAndBlockFurtherLogin() throws Exception {
        String adminToken = loginAsAdmin();
        String studentEmail = "suspendtarget." + System.nanoTime() + "@university.test";

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Suspend Target",
                                "email", studentEmail,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());

        login("/api/auth/students/login", studentEmail);

        List<Long> studentIds = new java.util.ArrayList<>();
        var listResult = mockMvc.perform(get("/api/admin/students").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        var students = objectMapper.readTree(listResult.getResponse().getContentAsString());
        Long studentId = null;
        for (var node : students) {
            if (node.get("email").asString().equals(studentEmail)) {
                studentId = node.get("id").asLong();
            }
        }

        mockMvc.perform(post("/api/admin/students/" + studentId + "/suspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(true));

        mockMvc.perform(post("/api/auth/students/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", studentEmail, "password", "supersecret123"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/students/" + studentId + "/unsuspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(false));

        mockMvc.perform(post("/api/auth/students/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", studentEmail, "password", "supersecret123"))))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanTakeDownAListing() throws Exception {
        String adminToken = loginAsAdmin();
        String employerToken = registerAndLoginCompany("takedowntarget");
        Long listingId = createListing(employerToken, "Takedown Target", List.of());
        String studentToken = registerAndLoginStudent("takedownwitness");

        mockMvc.perform(post("/api/admin/listings/" + listingId + "/takedown")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(get("/api/listings")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonNumericPathVariableIsRejectedAsBadRequestNotServerError() throws Exception {
        String adminToken = loginAsAdmin();

        mockMvc.perform(post("/api/admin/students/not-a-number/suspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedHttpMethodIsRejectedAsMethodNotAllowedNotServerError() throws Exception {
        String adminToken = loginAsAdmin();

        mockMvc.perform(put("/api/admin/metrics").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isMethodNotAllowed());
    }

    private String loginAsAdmin() throws Exception {
        String response = mockMvc.perform(post("/api/auth/admins/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asString();
    }
}
