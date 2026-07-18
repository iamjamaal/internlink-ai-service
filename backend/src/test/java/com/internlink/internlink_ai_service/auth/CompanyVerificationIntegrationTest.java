package com.internlink.internlink_ai_service.auth;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CompanyVerificationIntegrationTest extends IntegrationTestBase {

    @Test
    void newCompanyStartsUnverifiedAndVerifyEmailFlowMarksItVerified() throws Exception {
        String email = "verifyflow." + System.nanoTime() + "@acme.test";
        registerCompany(email, "Verify Flow Co");
        String token = login("/api/auth/companies/login", email);

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false));

        String verificationToken = verificationTokenFor("Verify Flow Co");
        assertThat(verificationToken).isNotBlank();

        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", verificationToken))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", verificationToken))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void companyEmailIsStoredEncryptedNotInPlaintext() throws Exception {
        String email = "atrest." + System.nanoTime() + "@acme.test";
        registerCompany(email, "At Rest Co");

        String storedValue = jdbcTemplate.queryForObject(
                "SELECT email FROM companies WHERE company_name = ?", String.class, "At Rest Co");

        assertThat(storedValue).isNotEqualTo(email).doesNotContain(email);
    }

    @Test
    void unknownVerificationTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", "not-a-real-token"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredVerificationTokenIsRejected() throws Exception {
        String email = "expiredflow." + System.nanoTime() + "@acme.test";
        registerCompany(email, "Expired Flow Co");

        String verificationToken = verificationTokenFor("Expired Flow Co");
        jdbcTemplate.update(
                "UPDATE companies SET verification_token_expires_at = ? WHERE company_name = ?",
                Timestamp.valueOf(LocalDateTime.now().minusHours(1)),
                "Expired Flow Co");

        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", verificationToken))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resendVerificationIssuesAFreshTokenAndRejectsWhenAlreadyVerified() throws Exception {
        String email = "resendflow." + System.nanoTime() + "@acme.test";
        registerCompany(email, "Resend Flow Co");
        String token = login("/api/auth/companies/login", email);

        String firstToken = verificationTokenFor("Resend Flow Co");

        mockMvc.perform(post("/api/companies/resend-verification")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        String secondToken = verificationTokenFor("Resend Flow Co");
        assertThat(secondToken).isNotBlank().isNotEqualTo(firstToken);

        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", firstToken))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", secondToken))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/companies/resend-verification")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void studentCannotResendCompanyVerification() throws Exception {
        String studentToken = registerAndLoginStudent("notacompany");

        mockMvc.perform(post("/api/companies/resend-verification")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unverifiedCompanyCannotCreateListingButVerifiedCompanyCan() throws Exception {
        String email = "unverifiedposter." + System.nanoTime() + "@acme.test";
        registerCompany(email, "Unverified Poster Co");
        String token = login("/api/auth/companies/login", email);

        mockMvc.perform(post("/api/companies/listings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Backend Intern"))))
                .andExpect(status().isForbidden());

        String verificationToken = verificationTokenFor("Unverified Poster Co");
        mockMvc.perform(post("/api/auth/companies/verify-email")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", verificationToken))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/companies/listings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Backend Intern"))))
                .andExpect(status().isCreated());
    }

    private void registerCompany(String email, String companyName) throws Exception {
        mockMvc.perform(post("/api/auth/companies/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", companyName,
                                "email", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());
    }

    private String verificationTokenFor(String companyName) {
        return jdbcTemplate.queryForObject(
                "SELECT verification_token FROM companies WHERE company_name = ?",
                String.class,
                companyName);
    }
}
