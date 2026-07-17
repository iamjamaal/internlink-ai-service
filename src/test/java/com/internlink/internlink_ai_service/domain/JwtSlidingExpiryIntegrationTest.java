package com.internlink.internlink_ai_service.domain;

import com.internlink.internlink_ai_service.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JwtSlidingExpiryIntegrationTest extends IntegrationTestBase {

    @Test
    void everyAuthenticatedRequestReceivesARenewedTokenThatCanItselfBeUsed() throws Exception {
        String token = registerAndLoginStudent("slidingexpiry");

        var firstResult = mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        String renewedToken = firstResult.getResponse().getHeader("X-Renewed-Token");
        assertThat(renewedToken).isNotBlank();

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer " + renewedToken))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedRequestsReceiveNoRenewedTokenHeader() throws Exception {
        mockMvc.perform(get("/api/students/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(result -> assertThat(result.getResponse().getHeader("X-Renewed-Token")).isNull());
    }
}
