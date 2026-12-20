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
    private const val INVALID_EMAIL = "Enter a valid email address."
    private const val PURCHASE_AMOUNT = "purchase amount"

    /** The words of one subject: what a person calls its fields, and the problems that get a sentence of their own. */
    private class Wording(
        val labels: Map<String, String> = emptyMap(),
        val sentences: Map<Pair<String, FieldViolation.Code>, String> = emptyMap(),
    )

    private val paymentPlan = Wording(
        labels = mapOf(
            "code" to "plan code",
            "name" to "plan name",
            "installments" to "number of installments",
            "frequency" to "payment frequency",
            "aprBasisPoints" to "interest rate",
            "minAmount" to "minimum purchase",
            "maxAmount" to "maximum purchase",
            "amount" to PURCHASE_AMOUNT,
            "status" to "plan status",
            "planId" to "plan",
        ),
        sentences = mapOf(("code" to FieldViolation.Code.INVALID_FORMAT) to CODE_FORMAT),
    )

    private val quote = Wording(
        labels = mapOf("amount" to PURCHASE_AMOUNT, "plan" to "payment plan", "startDate" to "start date"),
    )

    private val user = Wording(
        labels = mapOf(
            "firstName" to "name",
            "lastName" to "last name",
            "email" to "email address",
            "userId" to "user",
        ),
        sentences = missing("firstName", "Enter a name.") +
            missing("lastName", "Enter a last name.") +
            missing("email", "Enter an email address.") +
            mapOf(
                ("id" to FieldViolation.Code.REQUIRED) to UNKNOWN_USER,
                ("id" to FieldViolation.Code.INVALID) to UNKNOWN_USER,
                ("age" to FieldViolation.Code.REQUIRED) to "Enter your age.",
                ("age" to FieldViolation.Code.INVALID) to "The age must be a whole number.",
                ("age" to FieldViolation.Code.AT_LEAST) to "You must be at least 18 years old.",
                ("age" to FieldViolation.Code.AT_MOST) to "Enter a valid age.",
                ("email" to FieldViolation.Code.INVALID) to INVALID_EMAIL,
                ("email" to FieldViolation.Code.INVALID_FORMAT) to INVALID_EMAIL,
                ("email" to FieldViolation.Code.TOO_LONG) to INVALID_EMAIL,
            ),
    )

    private val merchant = Wording(
        labels = mapOf("merchantId" to "merchant"),
        sentences = missing("name", "Enter a name."),
    )

    private val loan = Wording(
        labels = mapOf(
            "merchantId" to "merchant",
            "amount" to PURCHASE_AMOUNT,
            "plan" to "payment plan",
            "startDate" to "start date",
            "userId" to "user",
            "loanId" to "loan",
        ),
        sentences = mapOf(
            ("merchantId" to FieldViolation.Code.REQUIRED) to "Choose a merchant.",
            // A decimal amount (10.5 cents) is not a number we can use, whatever the wording of the code.
            ("amount" to FieldViolation.Code.INVALID) to "The purchase amount must be a number.",
        ),
    )

    private val creditDecision = Wording(
        labels = mapOf("amount" to PURCHASE_AMOUNT, "userId" to "user"),
        sentences = mapOf(("amount" to FieldViolation.Code.INVALID) to "The purchase amount must be a number."),
    )

    /** A field with no special words is called by its API name. */
    private val request = Wording()

    private val moneyFields = setOf("minAmount", "maxAmount", "amount")

    fun of(violation: FieldViolation): String {
        val field = violation.field
        return when {
            field.startsWith("Requesting-") -> UNKNOWN_USER
            field == IDEMPOTENCY_KEY_FIELD -> requestKeySentence(violation)
            field == BODY -> READ_ERROR
            else -> {
                val wording = wordingOf(violation.subject)
                wording.sentences[field to violation.code]
                    ?: about(wording, field, violation.code, violation.params)
            }
        }
    }

    /** The key is about the request itself, so its sentences do not depend on what the operation is about. */
    private fun requestKeySentence(violation: FieldViolation) =
        if (violation.code == FieldViolation.Code.TOO_LONG) {
            "The request key can have at most ${violation.params["max"]} characters."
        } else {
            "Send a request key."
        }

    private fun about(
        wording: Wording,
        field: String,
        code: FieldViolation.Code,
        params: Map<String, Any>,
    ): String {
        val label = labelOf(wording, field)
        return when (code) {
            FieldViolation.Code.REQUIRED, FieldViolation.Code.BLANK -> "Enter the $label."
            FieldViolation.Code.NOT_A_NUMBER -> "The $label must be a number."
            FieldViolation.Code.INVALID, FieldViolation.Code.NOT_ALLOWED -> "Choose a valid $label."
            FieldViolation.Code.MALFORMED -> READ_ERROR
            FieldViolation.Code.INVALID_FORMAT -> "The $label has an invalid format."
            FieldViolation.Code.TOO_LONG -> "The $label can have at most ${params["max"]} characters."
            FieldViolation.Code.OUT_OF_RANGE ->
                "The $label must be between ${shown(field, params["min"])} and ${shown(field, params["max"])}."

            FieldViolation.Code.NOT_GREATER_THAN -> "The $label must be greater than ${shown(field, params["limit"])}."
            FieldViolation.Code.NOT_GREATER_THAN_FIELD ->
                "The $label must be greater than the ${labelOf(wording, params["field"].toString())}."

            FieldViolation.Code.NOT_IN_THE_PAST -> "The $label cannot be in the past."
            FieldViolation.Code.HAS_EMOJI -> "The $label cannot contain emojis."
            FieldViolation.Code.AT_LEAST -> "The $label must be at least ${shown(field, params["min"])}."
            FieldViolation.Code.AT_MOST -> "The $label must be at most ${shown(field, params["max"])}."
        }
    }

    private fun wordingOf(subject: Subject) = when (subject) {
        Subject.PAYMENT_PLAN -> paymentPlan
        Subject.QUOTE -> quote
        Subject.USER -> user
        Subject.MERCHANT -> merchant
        Subject.LOAN -> loan
        Subject.CREDIT_DECISION -> creditDecision
        Subject.REQUEST -> request
    }

    private fun labelOf(wording: Wording, field: String) = wording.labels[field] ?: field

    /** Both ways a value can be missing get the same sentence. */
    private fun missing(field: String, sentence: String) = mapOf(
        (field to FieldViolation.Code.REQUIRED) to sentence,
        (field to FieldViolation.Code.BLANK) to sentence,
    )

    /** A limit in the units of a screen: percentages for the rate, dollars for money. */
    private fun shown(field: String, limit: Any?): String {
        val number = BigDecimal(limit.toString())
        return when {
            field == "aprBasisPoints" -> "${number.movePointLeft(2).stripTrailingZeros().toPlainString()}%"
            field in moneyFields -> NumberFormat.getCurrencyInstance(Locale.US).format(number.movePointLeft(2))
            else -> number.toPlainString()
        }
    }

    /** The header that carries the request key, which is how the client names it in a problem. */
    const val IDEMPOTENCY_KEY_FIELD = "Idempotency-Key"

    /** How the request body as a whole is named in a violation (no field can be called that). */
    const val BODY = "<body>"
}
