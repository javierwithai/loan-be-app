package com.javiermediavillavegas.todoapp.controller.validator;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit test of {@link ValidationException}: a validation failure always reports at least one problem. */
class ValidationExceptionTest {

    @Test
    void rejectsAnEmptyListOfViolations() {
        List<FieldViolation> noViolations = List.of();

        assertThatThrownBy(() -> new ValidationException(noViolations))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A validation failure needs at least one violation");
    }

    @Test
    void keepsTheViolationsItWasGiven() {
        FieldViolation violation = new FieldViolation("title", FieldViolation.Code.REQUIRED, "Title is required.");

        ValidationException exception = new ValidationException(List.of(violation));

        assertThat(exception.violations()).containsExactly(violation);
    }
}
