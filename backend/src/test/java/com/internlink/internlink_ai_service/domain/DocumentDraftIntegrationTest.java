package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import com.internlink.internlink_ai_service.service.ai.AiDraftGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentDraftIntegrationTest extends IntegrationTestBase {

    @MockitoBean
    private AiDraftGenerator aiDraftGenerator;

    @Test
    void studentCanGenerateACoverLetterDraftTailoredToProfileAndOpportunity() throws Exception {
        when(aiDraftGenerator.generateDraft(anyString())).thenReturn("Dear Hiring Manager, ...");

        String employerToken = registerAndLoginCompany("aidraft");
        Long listingId = createListing(employerToken, "AI Draft Intern", List.of("Java"));

        String studentToken = registerAndLoginStudent("aidraftapplicant");
        mockMvc.perform(put("/api/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "personalEssay", "I love building things that help people."))))
                .andExpect(status().isOk());

        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentType").value("COVER_LETTER"))
                .andExpect(jsonPath("$.draftText").value("Dear Hiring Manager, ..."));

        verify(aiDraftGenerator).generateDraft(argThat(prompt ->
                prompt.contains("AI Draft Intern")
                        && prompt.contains("I love building things that help people.")
                        && prompt.contains("cover letter")));
    }

    @Test
    void studentCannotGenerateDraftForAnotherStudentsApplication() throws Exception {
        String employerToken = registerAndLoginCompany("aidraftprivacy");
        Long listingId = createListing(employerToken, "Privacy Draft Intern", List.of());

        String ownerToken = registerAndLoginStudent("aidraftowner");
        Long applicationId = apply(ownerToken, listingId);

        String intruderToken = registerAndLoginStudent("aidraftintruder");
        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + intruderToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonStudentCannotGenerateDraft() throws Exception {
        String employerToken = registerAndLoginCompany("aidraftnonstudent");
        Long listingId = createListing(employerToken, "Nonstudent Draft Intern", List.of());

        String studentToken = registerAndLoginStudent("aidraftnonstudentapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + employerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void draftMustBeApprovedBeforeItCanBeSubmittedAndThenCompanyCanSeeIt() throws Exception {
        when(aiDraftGenerator.generateDraft(anyString())).thenReturn("Dear Hiring Manager, approval flow...");

        String employerToken = registerAndLoginCompany("docapproval");
        Long listingId = createListing(employerToken, "Approval Flow Intern", List.of());

        String studentToken = registerAndLoginStudent("docapprovalapplicant");
        Long applicationId = apply(studentToken, listingId);

        MvcResult draftResult = mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        Long documentId = objectMapper.readTree(draftResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/documents")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/submit")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/approve")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/documents")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/approve")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/submit")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(get("/api/students/applications/" + applicationId + "/documents")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("SUBMITTED"));

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/documents")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].draftText").value("Dear Hiring Manager, approval flow..."));
    }

    @Test
    void studentCannotApproveOrSubmitAnotherStudentsDocument() throws Exception {
        when(aiDraftGenerator.generateDraft(anyString())).thenReturn("Draft text");

        String employerToken = registerAndLoginCompany("docintruder");
        Long listingId = createListing(employerToken, "Intruder Doc Intern", List.of());

        String ownerToken = registerAndLoginStudent("docintruderowner");
        Long applicationId = apply(ownerToken, listingId);

        MvcResult draftResult = mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isOk())
                .andReturn();
        Long documentId = objectMapper.readTree(draftResult.getResponse().getContentAsString()).get("id").asLong();

        String intruderToken = registerAndLoginStudent("docintruderintruder");
        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/approve")
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void companyCannotSeeDocumentsForAnotherCompanysApplication() throws Exception {
        when(aiDraftGenerator.generateDraft(anyString())).thenReturn("Draft text");

        String ownerToken = registerAndLoginCompany("docownerco");
        String intruderToken = registerAndLoginCompany("docintruderco");
        Long listingId = createListing(ownerToken, "Doc Isolation Intern", List.of());

        String studentToken = registerAndLoginStudent("docisolationapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/companies/applications/" + applicationId + "/documents")
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCanEditADraftBeforeApprovalButNotAfter() throws Exception {
        when(aiDraftGenerator.generateDraft(anyString())).thenReturn("Original draft text");

        String employerToken = registerAndLoginCompany("editdraft");
        Long listingId = createListing(employerToken, "Edit Draft Intern", List.of());

        String studentToken = registerAndLoginStudent("editdraftapplicant");
        Long applicationId = apply(studentToken, listingId);

        MvcResult draftResult = mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("documentType", "COVER_LETTER"))))
                .andExpect(status().isOk())
                .andReturn();
        Long documentId = objectMapper.readTree(draftResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/students/applications/" + applicationId + "/documents/" + documentId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("draftText", "Edited by the student"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.draftText").value("Edited by the student"));

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/" + documentId + "/approve")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/students/applications/" + applicationId + "/documents/" + documentId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("draftText", "Too late now"))))
                .andExpect(status().isConflict());
    }

    @Test
    void missingDocumentTypeIsRejected() throws Exception {
        String employerToken = registerAndLoginCompany("aidraftmissing");
        Long listingId = createListing(employerToken, "Missing Type Intern", List.of());

        String studentToken = registerAndLoginStudent("aidraftmissingapplicant");
        Long applicationId = apply(studentToken, listingId);

        mockMvc.perform(post("/api/students/applications/" + applicationId + "/documents/draft")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of())))
                .andExpect(status().isBadRequest());
    }
}
