package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DataExportIntegrationTest extends IntegrationTestBase {

    @Test
    void studentCanExportTheirOwnData() throws Exception {
        String employerToken = registerAndLoginCompany("exportstudentco");
        Long listingId = createListing(employerToken, "Export Intern", List.of());

        String studentToken = registerAndLoginStudent("exportstudent");
        apply(studentToken, listingId);

        mockMvc.perform(get("/api/students/me/export").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.email").exists())
                .andExpect(jsonPath("$.applications.length()").value(1))
                .andExpect(jsonPath("$.bookmarks").isArray())
                .andExpect(jsonPath("$.notifications").isArray());
    }

    @Test
    void companyCanExportTheirOwnData() throws Exception {
        String employerToken = registerAndLoginCompany("exportcompany");
        createListing(employerToken, "Export Co Intern", List.of());

        mockMvc.perform(get("/api/companies/me/export").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.companyName").exists())
                .andExpect(jsonPath("$.listings.length()").value(1));
    }

    @Test
    void universityCanExportTheirOwnData() throws Exception {
        String universityToken = registerAndLoginUniversity("exportuniversity");

        mockMvc.perform(get("/api/universities/me/export").header("Authorization", "Bearer " + universityToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").exists());
    }

    @Test
    void studentCannotExportAnotherRolesData() throws Exception {
        String studentToken = registerAndLoginStudent("exportforbidden");

        mockMvc.perform(get("/api/companies/me/export").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }
}
