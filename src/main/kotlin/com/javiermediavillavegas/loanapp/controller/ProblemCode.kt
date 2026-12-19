package com.javiermediavillavegas.loanapp.controller

import org.springframework.http.HttpStatus

/**
 * The "code" of our error responses (ARCHITECTURE.md, ERRORS). Each code is a precise reason and carries the HTTP
 * status it is answered with, so a code can never be paired with the wrong status.
 *
 * Features add their codes here together with the domain exception and the handler that use them.
 */
enum class ProblemCode(val status: HttpStatus) {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    PLAN_NOT_FOUND(HttpStatus.NOT_FOUND),
    PLAN_CODE_ALREADY_EXISTS(HttpStatus.CONFLICT),
    PLAN_ALREADY_RETIRED(HttpStatus.CONFLICT),
    PLAN_RETIRED(HttpStatus.UNPROCESSABLE_CONTENT),
    AMOUNT_NOT_ALLOWED_FOR_PLAN(HttpStatus.UNPROCESSABLE_CONTENT),
    AMOUNT_TOO_SMALL_FOR_PLAN(HttpStatus.UNPROCESSABLE_CONTENT),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND),
    USER_ALREADY_REGISTERED(HttpStatus.CONFLICT),
    EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT),
    MERCHANT_NOT_FOUND(HttpStatus.NOT_FOUND),
    LOAN_NOT_FOUND(HttpStatus.NOT_FOUND),
    OPERATION_ALREADY_PERFORMED(HttpStatus.CONFLICT),
    CREDIT_DECLINED(HttpStatus.UNPROCESSABLE_CONTENT),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
}
