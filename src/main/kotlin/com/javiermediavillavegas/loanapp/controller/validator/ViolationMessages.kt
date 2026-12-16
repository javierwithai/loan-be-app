package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.domain.exception.Subject
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/**
 * The sentence a user reads for each problem of a request. It lives here, and not in the domain, because it is
 * presentation: the labels a person uses for the fields, and the units (percentages, dollars) of the screens.
 */
internal object ViolationMessages {

    private const val READ_ERROR = "We could not read your request. Please try again."
    private const val UNKNOWN_USER = "We could not tell who you are. Please sign in again."
    private const val CODE_FORMAT =
        "The plan code must start with a capital letter and use only capital letters, digits and _."

    private val planLabels = mapOf(
        "code" to "plan code",
        "name" to "plan name",
        "installments" to "number of installments",
        "frequency" to "payment frequency",
        "aprBasisPoints" to "interest rate",
        "minAmount" to "minimum purchase",
        "maxAmount" to "maximum purchase",
        "amount" to "purchase amount",
        "status" to "plan status",
        "planId" to "plan",
    )

    private val quoteLabels = mapOf(
        "amount" to "purchase amount",
        "plan" to "payment plan",
        "startDate" to "start date",
    )

    private val moneyFields = setOf("minAmount", "maxAmount", "amount")

    fun of(violation: FieldViolation): String {
        val field = violation.field
        return when {
            field.startsWith("Requesting-") -> UNKNOWN_USER
            field == BODY -> READ_ERROR
            else -> about(violation.subject, field, violation.code, violation.params)
        }
    }

    private fun about(
        subject: Subject,
        field: String,
        code: FieldViolation.Code,
        params: Map<String, Any>,
    ): String {
        val label = labelOf(subject, field)
        return when (code) {
            FieldViolation.Code.REQUIRED, FieldViolation.Code.BLANK -> "Enter the $label."
            FieldViolation.Code.NOT_A_NUMBER -> "The $label must be a number."
            FieldViolation.Code.INVALID, FieldViolation.Code.NOT_ALLOWED -> "Choose a valid $label."
            FieldViolation.Code.MALFORMED -> READ_ERROR
            FieldViolation.Code.INVALID_FORMAT ->
                if (subject == Subject.PAYMENT_PLAN && field == "code") {
                    CODE_FORMAT
                } else {
                    "The $label has an invalid format."
                }

            FieldViolation.Code.TOO_LONG -> "The $label can have at most ${params["max"]} characters."
            FieldViolation.Code.OUT_OF_RANGE ->
                "The $label must be between ${shown(field, params["min"])} and ${shown(field, params["max"])}."

            FieldViolation.Code.NOT_GREATER_THAN -> "The $label must be greater than ${shown(field, params["limit"])}."
            FieldViolation.Code.NOT_GREATER_THAN_FIELD ->
                "The $label must be greater than the ${labelOf(subject, params["field"].toString())}."

            FieldViolation.Code.NOT_IN_THE_PAST -> "The $label cannot be in the past."
        }
    }

    private fun labelOf(subject: Subject, field: String): String {
        val labels = when (subject) {
            Subject.PAYMENT_PLAN -> planLabels
            Subject.QUOTE -> quoteLabels
            Subject.REQUEST -> emptyMap()
        }
        return labels[field] ?: field
    }

    /** A limit in the units of a screen: percentages for the rate, dollars for money. */
    private fun shown(field: String, limit: Any?): String {
        val number = BigDecimal(limit.toString())
        return when {
            field == "aprBasisPoints" -> "${number.movePointLeft(2).stripTrailingZeros().toPlainString()}%"
            field in moneyFields -> NumberFormat.getCurrencyInstance(Locale.US).format(number.movePointLeft(2))
            else -> number.toPlainString()
        }
    }

    /** How the request body as a whole is named in a violation (no field can be called that). */
    const val BODY = "<body>"
}
