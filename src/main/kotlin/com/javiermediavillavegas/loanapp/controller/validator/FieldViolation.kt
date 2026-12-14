package com.javiermediavillavegas.loanapp.controller.validator

/**
 * One problem found while validating a request (ARCHITECTURE.md, ERRORS).
 *
 * @param field the name as the client sent it: a JSON property, a query parameter or a header
 * @param code what is wrong, for clients to react to
 * @param message what is wrong, for humans; may change, clients must not rely on it
 */
data class FieldViolation(val field: String, val code: Code, val message: String) {

    /** What is wrong with a field. Validators add codes here when they need new ones. */
    enum class Code {
        REQUIRED,
        INVALID,

        /** The value could not even be read, e.g. a request body that is not valid JSON. */
        MALFORMED,
    }
}
