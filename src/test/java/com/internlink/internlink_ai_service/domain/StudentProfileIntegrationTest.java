package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StudentProfileIntegrationTest extends IntegrationTestBase {

    @Test
    void newStudentHasEmptyProfileDefaults() throws Exception {
        String token = registerAndLoginStudent("freshprofile");

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills").isEmpty())
                .andExpect(jsonPath("$.careerInterests").isEmpty())
                .andExpect(jsonPath("$.targetCompanies").isEmpty())
                .andExpect(jsonPath("$.willingToRelocate").value(false))
                .andExpect(jsonPath("$.background").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.personalEssay").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void studentCanSetFullProfileAndReadItBack() throws Exception {
        String token = registerAndLoginStudent("fullprofile");

        Map<String, Object> update = Map.of(
                "fullName", "Ama Updated",
                "background", "Third-year CS student passionate about backend systems.",
                "program", "Computer Science",
                "level", "Undergraduate",
                "skills", List.of("Java", "Spring Boot", "SQL"),
                "careerInterests", List.of("Backend Engineering", "Cloud"),
                "targetCompanies", List.of("Acme Corp", "Globex"),
                "preferredLocation", "Accra",
                "willingToRelocate", true,
                "personalEssay", "I'm a driven student who loves solving hard problems."
        );

        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ama Updated"))
                .andExpect(jsonPath("$.background").value("Third-year CS student passionate about backend systems."))
                .andExpect(jsonPath("$.program").value("Computer Science"))
                .andExpect(jsonPath("$.level").value("Undergraduate"))
                .andExpect(jsonPath("$.skills", org.hamcrest.Matchers.containsInAnyOrder("Java", "Spring Boot", "SQL")))
                .andExpect(jsonPath("$.careerInterests", org.hamcrest.Matchers.containsInAnyOrder("Backend Engineering", "Cloud")))
                .andExpect(jsonPath("$.targetCompanies", org.hamcrest.Matchers.containsInAnyOrder("Acme Corp", "Globex")))
                .andExpect(jsonPath("$.preferredLocation").value("Accra"))
                .andExpect(jsonPath("$.willingToRelocate").value(true))
                .andExpect(jsonPath("$.personalEssay").value("I'm a driven student who loves solving hard problems."));

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ama Updated"))
                .andExpect(jsonPath("$.skills", org.hamcrest.Matchers.containsInAnyOrder("Java", "Spring Boot", "SQL")));
    }

    @Test
    void partialUpdateLeavesOtherFieldsUnchanged() throws Exception {
        String token = registerAndLoginStudent("partialupdate");

        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "program", "Computer Science",
                                "skills", List.of("Java", "Python")))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "personalEssay", "Just added an essay."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.program").value("Computer Science"))
                .andExpect(jsonPath("$.skills", org.hamcrest.Matchers.containsInAnyOrder("Java", "Python")))
                .andExpect(jsonPath("$.personalEssay").value("Just added an essay."));
    }
}
