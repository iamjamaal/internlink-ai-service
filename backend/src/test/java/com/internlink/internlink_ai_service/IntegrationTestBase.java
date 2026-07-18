package com.internlink.internlink_ai_service;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE " +
                "application_stage_progress, applications, bookmarks, notifications, documents, " +
                "listing_required_skills, listings, pipeline_stages, " +
                "student_career_interests, student_skills, student_target_companies, " +
                "students, companies, universities " +
                "RESTART IDENTITY CASCADE");
    }

    protected String registerAndLoginStudent(String prefix) throws Exception {
        String email = prefix + "." + System.nanoTime() + "@university.test";
        mockMvc.perform(post("/api/auth/students/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Student " + prefix,
                                "email", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());
        return login("/api/auth/students/login", email);
    }

    protected String registerAndLoginCompany(String prefix) throws Exception {
        String email = prefix + "." + System.nanoTime() + "@acme.test";
        MvcResult result = mockMvc.perform(post("/api/auth/companies/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", "Company " + prefix,
                                "email", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated())
                .andReturn();
        Long companyId = objectMapper.readTree(result.getResponse().getContentAsString()).get("accountId").asLong();
        jdbcTemplate.update("UPDATE companies SET verified = true WHERE id = ?", companyId);
        return login("/api/auth/companies/login", email);
    }

    protected String registerAndLoginUniversity(String prefix) throws Exception {
        String email = prefix + "." + System.nanoTime() + "@edu.test";
        mockMvc.perform(post("/api/auth/universities/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "University " + prefix,
                                "contactEmail", email,
                                "password", "supersecret123",
                                "consentAccepted", true))))
                .andExpect(status().isCreated());
        return login("/api/auth/universities/login", email);
    }

    protected void setStudentUniversity(String studentToken, Long universityId) throws Exception {
        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("universityId", universityId))))
                .andExpect(status().isOk());
    }

    protected String login(String path, String email) throws Exception {
        String response = mockMvc.perform(post(path)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "supersecret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asString();
    }

    protected Long createListing(String employerToken, String title, List<String> requiredSkills) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/companies/listings")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", title,
                                "location", "Accra",
                                "requiredSkills", requiredSkills))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    protected Long apply(String studentToken, Long listingId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/students/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("listingId", listingId))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    protected void addStage(String employerToken, Long listingId, String name, String type) throws Exception {
        mockMvc.perform(post("/api/companies/listings/" + listingId + "/stages")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name, "type", type))))
                .andExpect(status().isCreated());
    }
}
