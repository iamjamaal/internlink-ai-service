package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SessionRevocationIntegrationTest extends IntegrationTestBase {

    @Test
    void logoutRevokesTheTokenUsedToLogOut() throws Exception {
        String token = registerAndLoginStudent("logoutstudent");

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesEvenAPreviouslyIssuedRenewedToken() throws Exception {
        String token = registerAndLoginStudent("logoutrenewedstudent");

        var firstResult = mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String renewedToken = firstResult.getResponse().getHeader("X-Renewed-Token");

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + renewedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void companyCanLogout() throws Exception {
        String token = registerAndLoginCompany("logoutcompany");

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
