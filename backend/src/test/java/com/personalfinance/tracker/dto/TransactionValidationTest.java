package com.personalfinance.tracker.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.personalfinance.tracker.model.TransactionType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class TransactionValidationTest {

    private static Validator validator;
    private static ObjectMapper objectMapper;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
        objectMapper = JsonMapper.builder().build();
    }

    @Test
    void validTransactionRequestHasNoViolations() {
        TransactionRequest request = new TransactionRequest(
                TransactionType.EXPENSE,
                new BigDecimal("450.00"),
                "Food",
                "Dinner",
                LocalDate.of(2026, 12, 28)
        );

        Set<ConstraintViolation<TransactionRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    void zeroAndNegativeAmountsFailValidation() {
        TransactionRequest zeroAmount = new TransactionRequest(
                TransactionType.INCOME, BigDecimal.ZERO, "Salary", null, LocalDate.of(2026, 12, 28));
        TransactionRequest negativeAmount = new TransactionRequest(
                TransactionType.EXPENSE, new BigDecimal("-100.00"), "Food", null, LocalDate.of(2026, 12, 28));

        assertThat(validator.validate(zeroAmount)).anyMatch(v -> v.getPropertyPath().toString().equals("amount"));
        assertThat(validator.validate(negativeAmount)).anyMatch(v -> v.getPropertyPath().toString().equals("amount"));
    }

    @Test
    void blankCategoryMissingDateAndTooLongNoteFailValidation() {
        String longNote = "a".repeat(251);
        TransactionRequest invalid = new TransactionRequest(
                TransactionType.EXPENSE, new BigDecimal("25.50"), "   ", longNote, null);

        Set<ConstraintViolation<TransactionRequest>> violations = validator.validate(invalid);

        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("category"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("note"));
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("date"));
    }

    @Test
    void invalidTypeAndInvalidDateJsonFailDeserialization() {
        String invalidTypeJson = """
                {"type":"TRANSFER","amount":50,"category":"Food","date":"2026-12-28"}
                """;
        String invalidDateJson = """
                {"type":"EXPENSE","amount":50,"category":"Food","date":"28-12-2026"}
                """;

        assertThatThrownBy(() -> objectMapper.readValue(invalidTypeJson, TransactionRequest.class))
                .isInstanceOf(JacksonException.class);
        assertThatThrownBy(() -> objectMapper.readValue(invalidDateJson, TransactionRequest.class))
                .isInstanceOf(JacksonException.class);
    }
}
