package com.personalfinance.tracker.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.personalfinance.tracker.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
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

    @Test
    void handleMissingParamAndMethodNotSupportedReturnCleanClientStatuses() {
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/budgets");

        ResponseEntity<ApiErrorResponse> missingParamResponse = exceptionHandler.handleMissingParam(
                new MissingServletRequestParameterException("month", "Integer"), request);
        assertThat(missingParamResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missingParamResponse.getBody().message()).isEqualTo("Missing required parameter 'month'");

        ResponseEntity<ApiErrorResponse> methodResponse = exceptionHandler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("PATCH"), request);
        assertThat(methodResponse.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(methodResponse.getBody().status()).isEqualTo(405);
    }

    @Test
    void handleDuplicateKeyReturns409WithoutLeakingIndexDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/budgets");
        ResponseEntity<ApiErrorResponse> response = exceptionHandler.handleDuplicateKey(
                new DuplicateKeyException("E11000 duplicate key error collection: budgets index: user_category_month_year_unique_idx"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().message()).doesNotContain("E11000");
    }
}
