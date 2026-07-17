package com.internlink.internlink_ai_service.exception;

import com.internlink.internlink_ai_service.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void responseStatusExceptionPreservesItsOwnStatusAndReason() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Subscribe to continue");

        ResponseEntity<ErrorResponse> response = handler.handleResponseStatusException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(response.getBody().getMessage()).isEqualTo("Subscribe to continue");
    }

    @Test
    void unexpectedExceptionsAreReportedAsInternalServerErrorWithoutLeakingDetails() {
        IllegalStateException ex = new IllegalStateException("something only a stack trace should reveal");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getMessage()).isEqualTo("An unexpected error occurred");
    }
}
