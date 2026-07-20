package com.flowora.hr.modules.transfer.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CreateResignationIntentRequestValidationTests {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsExpectedResignationDateBeforeToday() {
        var request = new CreateResignationIntentRequest(
                LocalDate.now().minusDays(1), "PERSONAL_DEVELOPMENT", null, null, "request-1");

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void allowsTodayOrAnOmittedExpectedResignationDate() {
        var today = new CreateResignationIntentRequest(
                LocalDate.now(), "PERSONAL_DEVELOPMENT", null, null, "request-1");
        var omitted = new CreateResignationIntentRequest(
                null, "PERSONAL_DEVELOPMENT", null, null, "request-2");

        assertThat(validator.validate(today)).isEmpty();
        assertThat(validator.validate(omitted)).isEmpty();
    }
}
