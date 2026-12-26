package com.personalfinance.tracker.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.personalfinance.tracker.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void handleNotFoundReturnsSafe404Payload() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/unknown");
        NoResourceFoundException ex = new NoResourceFoundException(HttpMethod.GET, "/api/unknown", null);

        ResponseEntity<ApiErrorResponse> response = exceptionHandler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().path()).isEqualTo("/api/unknown");
        assertThat(response.getBody().message()).isEqualTo("Requested resource was not found");
    }

    @Test
    void handleGenericExceptionDoesNotLeakInternalMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/health/db");
        RuntimeException ex = new RuntimeException("mongodb+srv://secret-user:secret-pass@cluster");

        ResponseEntity<ApiErrorResponse> response = exceptionHandler.handleGenericException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
    }
}
