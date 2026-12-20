package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation
import com.javiermediavillavegas.loanapp.controller.validator.ValidationException
import com.javiermediavillavegas.loanapp.controller.validator.ViolationMessages
import com.javiermediavillavegas.loanapp.domain.exception.AmountNotAllowedForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.AmountTooSmallForPlanException
import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanAlreadyRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeAlreadyExistsException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanCodeNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.PaymentPlanRetiredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import jakarta.servlet.http.HttpServletRequest
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import org.slf4j.LoggerFactory
import org.springframework.beans.TypeMismatchException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.util.ClassUtils
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.ServletRequestBindingException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.ServletWebRequest
import org.springframework.web.context.request.WebRequest
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler
import tools.jackson.core.JacksonException
import tools.jackson.core.exc.StreamReadException

/**
 * The single place where exceptions become HTTP responses (ARCHITECTURE.md, ERRORS). Bodies are Problem Details
 * (RFC 9457) with our own "code".
 *
 * Extending [ResponseEntityExceptionHandler] keeps Spring's own Problem Details for its request errors (unknown
 * route, wrong HTTP method...); those have no "code". The exception are problems with the content of the request
 * that Spring detects before our validators run (missing header or parameter, wrong type, missing or unreadable
 * body): they are answered as VALIDATION_FAILED, like our validators' errors.
 */
@RestControllerAdvice
class ApiExceptionHandler : ResponseEntityExceptionHandler() {

    @ExceptionHandler(ValidationException::class)
    internal fun validationFailed(exception: ValidationException, request: HttpServletRequest): ProblemDetail {
        logRefusal(request, unreadableForLog(exception.violations))
        return validationProblem(exception.violations)
    }

    /**
     * The exceptions of the domain. The detail is built here from the exception's data: the domain knows nothing about
     * HTTP. Values that break a rule get the same answer as the controller's own validators give.
     *
     * Each one is a refusal of the business, so it is logged here, once, where it is handled.
     */
    @ExceptionHandler(DomainException::class)
    internal fun domainException(exception: DomainException, request: HttpServletRequest): ProblemDetail {
        logRefusal(request, refusalForLog(exception))
        return when (exception) {
            is ValidationFailedException ->
                validationProblem(
                    exception.violations.map { FieldViolation.of(exception.subject, it) }
                )

            is ForbiddenException ->
                problem(ProblemCode.FORBIDDEN, "You do not have permission to do this.")

            is PaymentPlanNotFoundException, is PaymentPlanCodeNotFoundException ->
                problem(ProblemCode.PLAN_NOT_FOUND, "We could not find that payment plan.")

            is PaymentPlanCodeAlreadyExistsException ->
                problem(
                    ProblemCode.PLAN_CODE_ALREADY_EXISTS,
                    "There is already a plan with the code ${exception.code}. Choose another code.",
                )

            is PaymentPlanAlreadyRetiredException ->
                problem(ProblemCode.PLAN_ALREADY_RETIRED, "This plan is already retired.")

            is PaymentPlanRetiredException ->
                problem(ProblemCode.PLAN_RETIRED, "This plan is not offered any more.")

            is AmountNotAllowedForPlanException ->
                problem(
                    ProblemCode.AMOUNT_NOT_ALLOWED_FOR_PLAN,
                    "This plan accepts purchases from ${dollars(exception.minAmount)} " +
                        "to ${dollars(exception.maxAmount)}.",
                ).also {
                    val limits = mapOf("minAmount" to exception.minAmount, "maxAmount" to exception.maxAmount)
                    it.setProperty("params", limits)
                }

            is AmountTooSmallForPlanException ->
                problem(ProblemCode.AMOUNT_TOO_SMALL_FOR_PLAN, "The purchase is too small to split with this plan.")

            is UserAlreadyRegisteredException ->
                problem(ProblemCode.USER_ALREADY_REGISTERED, "You are already registered.")

            is EmailAlreadyRegisteredException ->
                problem(ProblemCode.EMAIL_ALREADY_REGISTERED, "That email address is already registered.")

            is UserNotFoundException -> problem(ProblemCode.USER_NOT_FOUND, "We could not find that user.")

            is MerchantNotFoundException -> problem(ProblemCode.MERCHANT_NOT_FOUND, "We could not find that merchant.")

            is LoanNotFoundException -> problem(ProblemCode.LOAN_NOT_FOUND, "We could not find that loan.")

            is OperationAlreadyPerformedException ->
                problem(ProblemCode.OPERATION_ALREADY_PERFORMED, "The operation has already been performed.")

            is CreditDeclinedException -> creditDeclinedProblem(exception)
        }
    }

    /**
     * Anything nobody planned for. The body never reveals the exception: it may contain internals. It carries the
     * request id instead (when the [RequestIdFilter] set one), so the caller can quote it and we can find the log
     * line.
     */
    @ExceptionHandler(Exception::class)
    internal fun unexpected(exception: Exception, request: HttpServletRequest): ProblemDetail {
        LOG.error(
            "Failed {} {}, user {}",
            request.method,
            request.requestURI,
            requestingUserForLog(request),
            exception,
        )
        val problem = problem(ProblemCode.INTERNAL_ERROR, "Something went wrong on our side. Please try again.")
        val requestId = request.getAttribute(RequestIdFilter.ATTRIBUTE)
        if (requestId is String) {
            problem.setProperty("requestId", requestId)
        }
        return problem
    }

    // The overrides of Spring's handlers are public, not protected: Kotlin gives no package access, and the unit
    // tests of this package call them directly.
    public override fun handleServletRequestBindingException(
        exception: ServletRequestBindingException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        if (exception is MissingRequestHeaderException) {
            return validationFailure(
                exception, headers, request,
                FieldViolation(Subject.REQUEST, exception.headerName, FieldViolation.Code.REQUIRED),
            )
        }
        return super.handleServletRequestBindingException(exception, headers, status, request)
    }

    public override fun handleMissingServletRequestParameter(
        exception: MissingServletRequestParameterException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? =
        validationFailure(
            exception, headers, request,
            FieldViolation(subjectOf(request), exception.parameterName, FieldViolation.Code.REQUIRED),
        )

    /** A path variable, query parameter or header whose value cannot be converted (e.g. /users/abc/tasks). */
    public override fun handleTypeMismatch(
        exception: TypeMismatchException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val name = if (exception is MethodArgumentTypeMismatchException) exception.name else exception.propertyName
        if (name == null) {
            return super.handleTypeMismatch(exception, headers, status, request)
        }
        return validationFailure(
            exception, headers, request,
            FieldViolation(subjectOf(request), name, codeForType(exception.requiredType)),
        )
    }

    /** A body that is missing, is not JSON, or has a value of the wrong type for a field. */
    public override fun handleHttpMessageNotReadable(
        exception: HttpMessageNotReadableException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val violation = unreadableBodyViolation(exception, subjectOf(request))
        return validationFailure(exception, headers, request, violation)
    }

    private fun validationFailure(
        exception: Exception,
        headers: HttpHeaders,
        request: WebRequest,
        violation: FieldViolation,
    ): ResponseEntity<Any>? {
        // Spring's handlers give a WebRequest; in a servlet application it is always a ServletWebRequest.
        logRefusal((request as ServletWebRequest).request, unreadableForLog(listOf(violation)))
        val problem = validationProblem(listOf(violation))
        return handleExceptionInternal(exception, problem, headers, ProblemCode.VALIDATION_FAILED.status, request)
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(ApiExceptionHandler::class.java)

        private const val BODY = ViolationMessages.BODY

        /** A refusal is logged once, here, where the request is answered. */
        fun logRefusal(request: HttpServletRequest, reason: String) {
            LOG.warn(
                "Refused {} {}: {}, user {}",
                request.method,
                request.requestURI,
                reason,
                requestingUserForLog(request),
            )
        }

        /** The names of the fields of a request that cannot be read: never what the caller sent in them. */
        fun unreadableForLog(violations: List<FieldViolation>): String =
            "${ProblemCode.VALIDATION_FAILED}, fields ${violations.joinToString { it.field }}"

        /** Why the business refused, with ids, codes and field names only: never the values that were sent. */
        fun refusalForLog(exception: DomainException): String =
            when (exception) {
                is ValidationFailedException ->
                    "${ProblemCode.VALIDATION_FAILED}, fields ${exception.violations.joinToString { it.property }}"

                is ForbiddenException -> ProblemCode.FORBIDDEN.name
                is PaymentPlanNotFoundException -> "${ProblemCode.PLAN_NOT_FOUND}, plan ${exception.planId}"
                is PaymentPlanCodeAlreadyExistsException ->
                    "${ProblemCode.PLAN_CODE_ALREADY_EXISTS}, code ${exception.code}"

                is PaymentPlanAlreadyRetiredException ->
                    "${ProblemCode.PLAN_ALREADY_RETIRED}, plan ${exception.planId}"

                is PaymentPlanCodeNotFoundException -> "${ProblemCode.PLAN_NOT_FOUND}, plan ${exception.code}"
                is PaymentPlanRetiredException -> "${ProblemCode.PLAN_RETIRED}, plan ${exception.code}"
                is AmountNotAllowedForPlanException ->
                    "${ProblemCode.AMOUNT_NOT_ALLOWED_FOR_PLAN}, plan ${exception.code}"

                is AmountTooSmallForPlanException ->
                    "${ProblemCode.AMOUNT_TOO_SMALL_FOR_PLAN}, plan ${exception.code}"

                is UserNotFoundException -> "${ProblemCode.USER_NOT_FOUND}, id ${exception.userId}"
                is UserAlreadyRegisteredException -> "${ProblemCode.USER_ALREADY_REGISTERED}, id ${exception.userId}"
                is EmailAlreadyRegisteredException -> ProblemCode.EMAIL_ALREADY_REGISTERED.name
                is MerchantNotFoundException -> "${ProblemCode.MERCHANT_NOT_FOUND}, merchant ${exception.merchantId}"
                is LoanNotFoundException -> "${ProblemCode.LOAN_NOT_FOUND}, loan ${exception.loanId}"
                is OperationAlreadyPerformedException -> ProblemCode.OPERATION_ALREADY_PERFORMED.name
                is CreditDeclinedException ->
                    "${ProblemCode.CREDIT_DECLINED}, reasons " +
                        exception.reasons.joinToString { CreditReasonMessages.of(it).code }
            }

        fun unreadableBodyViolation(exception: HttpMessageNotReadableException, subject: Subject): FieldViolation {
            val jackson = jacksonCause(exception)
            return when {
                // Spring raises it without a cause when a required body is absent.
                jackson == null && exception.cause == null ->
                    FieldViolation(Subject.REQUEST, BODY, FieldViolation.Code.REQUIRED)

                jackson == null || jackson is StreamReadException ->
                    FieldViolation(Subject.REQUEST, BODY, FieldViolation.Code.MALFORMED)

                else -> {
                    val path = jsonPath(jackson.path)
                    FieldViolation(subject, path.ifEmpty { BODY }, FieldViolation.Code.INVALID)
                }
            }
        }

        fun jacksonCause(exception: Throwable): JacksonException? =
            generateSequence(exception.cause) { it.cause }.filterIsInstance<JacksonException>().firstOrNull()

        /**
         * The field as the client wrote it in the JSON, e.g. "title" or "items[0].quantity". Jackson gives every step
         * of the path either a property name or, inside an array, an index.
         */
        fun jsonPath(references: Iterable<JacksonException.Reference>): String {
            val path = StringBuilder()
            for (reference in references) {
                if (reference.propertyName != null) {
                    if (path.isNotEmpty()) {
                        path.append('.')
                    }
                    path.append(reference.propertyName)
                } else {
                    path.append('[').append(reference.index).append(']')
                }
            }
            return path.toString()
        }

        /** A number is expected where the required type is one; for any other type the value is just not valid. */
        fun codeForType(requiredType: Class<*>?): FieldViolation.Code {
            val numeric = requiredType != null &&
                Number::class.java.isAssignableFrom(ClassUtils.resolvePrimitiveIfNecessary(requiredType))
            return if (numeric) FieldViolation.Code.NOT_A_NUMBER else FieldViolation.Code.INVALID
        }

        /** The loan was not approved: the detail says every reason in words, and `reasons` has them for a client. */
        fun creditDeclinedProblem(exception: CreditDeclinedException): ProblemDetail {
            val reasons = exception.reasons.map(CreditReasonMessages::of)
            val problem = problem(
                ProblemCode.CREDIT_DECLINED,
                "The loan was not approved. " + reasons.joinToString(" ") { it.message },
            )
            problem.setProperty("reasons", reasons)
            return problem
        }

        fun validationProblem(violations: List<FieldViolation>): ProblemDetail {
            val count = violations.size
            val problem = problem(
                ProblemCode.VALIDATION_FAILED,
                "Please correct $count ${if (count == 1) "field." else "fields."}",
            )
            problem.setProperty("errors", violations)
            return problem
        }

        fun problem(code: ProblemCode, detail: String): ProblemDetail {
            val problem = ProblemDetail.forStatusAndDetail(code.status, detail)
            problem.setProperty("code", code.name)
            return problem
        }
    }
}

/** An amount in cents as a person reads it: $1,000.00. */
internal fun dollars(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.US).format(BigDecimal.valueOf(cents, 2))

/** The errors Spring finds come with no subject: it is the one of the resource the request was for. */
private fun subjectOf(request: WebRequest): Subject {
    val servletRequest = (request as ServletWebRequest).request
    val path = servletRequest.requestURI.removePrefix(servletRequest.contextPath)
    return when {
        path.startsWith(PAYMENT_PLANS_PATH) -> Subject.PAYMENT_PLAN
        path.startsWith(QUOTES_PATH) -> Subject.QUOTE
        LOANS_OF_A_USER.matches(path) -> Subject.LOAN
        path.startsWith(USERS_PATH) -> Subject.USER
        path.startsWith(MERCHANTS_PATH) -> Subject.MERCHANT
        else -> Subject.REQUEST
    }
}

/** The loans of a user live under the user's path, so they have to be told apart from the user's own endpoints. */
private val LOANS_OF_A_USER = Regex("$USERS_PATH/[^/]+/loans(/.*)?")
