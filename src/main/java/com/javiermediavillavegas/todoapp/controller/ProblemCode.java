package com.javiermediavillavegas.todoapp.controller;

import org.springframework.http.HttpStatus;

/**
 * The "code" of our error responses (ARCHITECTURE.md, ERRORS). Each code is a precise reason and carries the HTTP
 * status it is answered with, so a code can never be paired with the wrong status.
 *
 * <p>Features add their codes here together with the domain exception and the handler that use them.
 */
public enum ProblemCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ProblemCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
