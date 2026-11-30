package com.javiermediavillavegas.todoapp.controller.validator;

/**
 * One problem found while validating a request (ARCHITECTURE.md, ERRORS).
 *
 * @param field   the name as the client sent it: a JSON property, a query parameter or a header
 * @param code    what is wrong, for clients to react to
 * @param message what is wrong, for humans; may change, clients must not rely on it
 */
public record FieldViolation(String field, Code code, String message) {

    /** What is wrong with a field. Validators add codes here when they need new ones. */
    public enum Code {
        REQUIRED,
        INVALID,
        /** The value could not even be read, e.g. a request body that is not valid JSON. */
        MALFORMED
    }
}
