package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountErasureIntegrationTest extends IntegrationTestBase {

    @Test
    void erasingAStudentAccountRevokesTheTokenAndBlocksFutureLogin() throws Exception {
        String email = "erasestudent." + System.nanoTime() + "@university.test";
        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Erase Me",
                                "email", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());
        String token = login("/api/auth/students/login", email);

        mockMvc.perform(delete("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/students/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "supersecret123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void erasingACompanyAccountHidesItsListingsFromStudents() throws Exception {
        String employerToken = registerAndLoginCompany("erasecompany");
        Long listingId = createListing(employerToken, "About To Be Erased Intern", List.of());

        mockMvc.perform(delete("/api/companies/me").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isNoContent());

        String studentToken = registerAndLoginStudent("erasecompanystudent");
        var result = mockMvc.perform(get("/api/listings").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();

        List<Long> ids = new java.util.ArrayList<>();
        for (var node : objectMapper.readTree(result.getResponse().getContentAsString())) {
            ids.add(node.get("id").asLong());
        }
        assertThat(ids).doesNotContain(listingId);
    }

    @Test
    void erasedCompanyCannotLogBackIn() throws Exception {
        String email = "eraseco." + System.nanoTime() + "@acme.test";
        mockMvc.perform(post("/api/auth/companies/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", "Erase Co",
                                "email", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());
        String token = login("/api/auth/companies/login", email);

        mockMvc.perform(delete("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/companies/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "supersecret123"))))
                .andExpect(status().isUnauthorized());
    }
}
