package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SuspensionEnforcementIntegrationTest extends IntegrationTestBase {

    private static final String ADMIN_EMAIL = "admin@internlink.local";
    private static final String ADMIN_PASSWORD = "ChangeMeNow123!";

    @Test
    void suspendingAStudentImmediatelyRevokesTheirExistingToken() throws Exception {
        String studentToken = registerAndLoginStudent("revoketarget");

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        String adminToken = loginAsAdmin();
        Long studentId = findStudentIdByToken(adminToken, studentToken);

        mockMvc.perform(post("/api/admin/students/" + studentId + "/suspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/admin/students/" + studentId + "/unsuspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
    }

    @Test
    void suspendingACompanyHidesItsListingsAndBlocksNewApplications() throws Exception {
        String employerToken = registerAndLoginCompany("suspendedemployer");
        Long listingId = createListing(employerToken, "Suspended Employer Listing", List.of());
        String studentToken = registerAndLoginStudent("suspendedemployerwitness");

        mockMvc.perform(get("/api/listings").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        String adminToken = loginAsAdmin();
        Long companyId = findCompanyIdByToken(adminToken, employerToken);

        mockMvc.perform(post("/api/admin/companies/" + companyId + "/suspend")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/listings").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings/" + listingId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isConflict());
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

    private Long findStudentIdByToken(String adminToken, String studentToken) throws Exception {
        String meResponse = mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String email = objectMapper.readTree(meResponse).get("email").asString();

        String listResponse = mockMvc.perform(get("/api/admin/students").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var students = objectMapper.readTree(listResponse);
        for (var node : students) {
            if (node.get("email").asString().equals(email)) {
                return node.get("id").asLong();
            }
        }
        throw new IllegalStateException("Student not found in admin listing");
    }

    private Long findCompanyIdByToken(String adminToken, String employerToken) throws Exception {
        String meResponse = mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String email = objectMapper.readTree(meResponse).get("email").asString();

        String listResponse = mockMvc.perform(get("/api/admin/companies").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var companies = objectMapper.readTree(listResponse);
        for (var node : companies) {
            if (node.get("email").asString().equals(email)) {
                return node.get("id").asLong();
            }
        }
        throw new IllegalStateException("Company not found in admin listing");
    }
}
