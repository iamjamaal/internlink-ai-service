package com.internlink.internlink_ai_service.auth;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthFlowIntegrationTest extends IntegrationTestBase {

    @Test
    void studentCanRegisterLoginAndAccessOwnProfile() throws Exception {
        String email = "roundtrip.student." + System.nanoTime() + "@university.test";

        Map<String, Object> registerBody = Map.of(
                "fullName", "Round Trip Student",
                "email", email,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.token").exists());

        String token = login("/api/auth/students/login", email);

        mockMvc.perform(get("/api/students/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        Map<String, Object> matchBody = Map.of(
                "student", Map.of("skills", java.util.List.of("Java")),
                "internships", java.util.List.of()
        );
        mockMvc.perform(post("/api/match")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matchBody)))
                .andExpect(status().isOk());
    }

    @Test
    void studentCanLoginWithPhoneNumberInsteadOfEmail() throws Exception {
        String email = "phonelogin.student." + System.nanoTime() + "@university.test";
        String phoneNumber = "+233" + System.nanoTime() % 1_000_000_000L;

        Map<String, Object> registerBody = Map.of(
                "fullName", "Phone Login Student",
                "email", email,
                "phoneNumber", phoneNumber,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated());

        String token = login("/api/auth/students/login", phoneNumber);

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void phoneOnlyStudentCanRegisterLoginAndAccessOwnProfile() throws Exception {
        String phoneNumber = "+233" + System.nanoTime() % 1_000_000_000L;

        Map<String, Object> registerBody = Map.of(
                "fullName", "Phone Only Student",
                "phoneNumber", phoneNumber,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/students/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", phoneNumber, "password", "supersecret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(phoneNumber))
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asString();

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value(phoneNumber));
    }

    @Test
    void studentCanRegisterWithPhoneNumberOnly() throws Exception {
        String phoneNumber = "+233" + System.nanoTime() % 1_000_000_000L;

        Map<String, Object> registerBody = Map.of(
                "fullName", "Phone Only Student",
                "phoneNumber", phoneNumber,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.token").exists());

        String token = login("/api/auth/students/login", phoneNumber);

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void registeringWithNeitherEmailNorPhoneNumberIsRejected() throws Exception {
        Map<String, String> registerBody = Map.of(
                "fullName", "No Identifier Student",
                "password", "supersecret123"
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateStudentPhoneNumberIsRejectedWithConflict() throws Exception {
        String phoneNumber = "+233" + System.nanoTime() % 1_000_000_000L;
        Map<String, Object> firstRegisterBody = Map.of(
                "fullName", "First Phone Student",
                "email", "firstphone." + System.nanoTime() + "@university.test",
                "phoneNumber", phoneNumber,
                "password", "supersecret123",
                "consentAccepted", true
        );
        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstRegisterBody)))
                .andExpect(status().isCreated());

        Map<String, Object> secondRegisterBody = Map.of(
                "fullName", "Second Phone Student",
                "email", "secondphone." + System.nanoTime() + "@university.test",
                "phoneNumber", phoneNumber,
                "password", "supersecret123",
                "consentAccepted", true
        );
        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(secondRegisterBody)))
                .andExpect(status().isConflict());
    }

    @Test
    void companyCanRegisterLoginAndAccessOwnProfile() throws Exception {
        String email = "roundtrip.company." + System.nanoTime() + "@acme.test";

        Map<String, Object> registerBody = Map.of(
                "companyName", "Acme Corp",
                "email", email,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/companies/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EMPLOYER"))
                .andExpect(jsonPath("$.token").exists());

        String token = login("/api/auth/companies/login", email);

        mockMvc.perform(get("/api/companies/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.companyName").value("Acme Corp"));

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateStudentEmailIsRejectedWithConflict() throws Exception {
        String email = "duplicate.student." + System.nanoTime() + "@university.test";
        Map<String, Object> registerBody = Map.of(
                "fullName", "Duplicate Student",
                "email", email,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isConflict());
    }

    @Test
    void loginWithWrongPasswordIsRejected() throws Exception {
        String email = "wrongpass.student." + System.nanoTime() + "@university.test";
        Map<String, Object> registerBody = Map.of(
                "fullName", "Wrong Pass Student",
                "email", email,
                "password", "supersecret123",
                "consentAccepted", true
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated());

        Map<String, String> loginBody = Map.of("email", email, "password", "totallywrong");

        mockMvc.perform(post("/api/auth/students/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registeringWithoutAcceptingConsentIsRejected() throws Exception {
        Map<String, Object> registerBody = Map.of(
                "fullName", "No Consent Student",
                "email", "noconsent." + System.nanoTime() + "@university.test",
                "password", "supersecret123"
        );

        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isBadRequest());
    }
}
