package com.javiermediavillavegas.todoapp.controller.validator;

import java.util.List;

/**
 * Thrown by validators when a request is not valid. Carries every problem found, not only the first one. Mapped to a
 * 400 VALIDATION_FAILED response by the controller's exception handler.
 */
// Exceptions are Serializable only because Throwable is. The app never uses Java serialization, so a
// serialVersionUID or serializable fields would protect nothing.
@SuppressWarnings("serial")
public class ValidationException extends RuntimeException {

    private final List<FieldViolation> violations;

    public ValidationException(List<FieldViolation> violations) {
        if (violations.isEmpty()) {
            throw new IllegalArgumentException("A validation failure needs at least one violation");
        }
        super("Invalid request: " + violations);
        this.violations = List.copyOf(violations);
    }

    public List<FieldViolation> violations() {
        return violations;
    }
}
