package com.javiermediavillavegas.loanapp.domain.validators

import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import org.springframework.stereotype.Component

/**
 * The rules about the values of a payment plan. Reports every problem at once, in the order of the plan's fields, as
 * one [ValidationFailedException].
 */
@Component
class PaymentPlanValidator {

    /** The frequency needs no check: it is an enum, so it can only hold a valid value. */
    fun validate(values: PaymentPlanValues) {
        val violations = listOfNotNull(
            codeViolation(values.code),
            nameViolation(values.name),
            installmentsViolation(values.installments),
            aprViolation(values.aprBasisPoints),
            minAmountViolation(values.minAmount),
            maxAmountViolation(values.minAmount, values.maxAmount),
        )
        if (violations.isNotEmpty()) {
            throw ValidationFailedException(Subject.PAYMENT_PLAN, violations)
        }
    }

    private fun codeViolation(code: String): DomainViolation? =
        when {
            !CODE_FORMAT.matches(code) -> DomainViolation("code", ViolationRule.INVALID_FORMAT)

            code.length > MAX_CODE_LENGTH ->
                DomainViolation("code", ViolationRule.TOO_LONG, mapOf("max" to MAX_CODE_LENGTH))

            else -> null
        }

    private fun nameViolation(name: String): DomainViolation? =
        when {
            name.isBlank() -> DomainViolation("name", ViolationRule.BLANK)
            name.length > MAX_NAME_LENGTH ->
                DomainViolation("name", ViolationRule.TOO_LONG, mapOf("max" to MAX_NAME_LENGTH))
            else -> null
        }

    private fun installmentsViolation(installments: Int): DomainViolation? =
        if (installments in INSTALLMENTS) {
            null
        } else {
            DomainViolation("installments", ViolationRule.OUT_OF_RANGE, rangeParams(INSTALLMENTS))
        }

    private fun aprViolation(aprBasisPoints: Int): DomainViolation? =
        if (aprBasisPoints in APR_BASIS_POINTS) {
            null
        } else {
            DomainViolation("aprBasisPoints", ViolationRule.OUT_OF_RANGE, rangeParams(APR_BASIS_POINTS))
        }

    private fun minAmountViolation(minAmount: Long): DomainViolation? =
        if (minAmount > 0) {
            null
        } else {
            DomainViolation("minAmount", ViolationRule.NOT_GREATER_THAN, mapOf("limit" to 0))
        }

    /** Only compared with a valid minimum, so one mistake is not reported twice. */
    private fun maxAmountViolation(minAmount: Long, maxAmount: Long): DomainViolation? =
        if (minAmount <= 0 || maxAmount > minAmount) {
            null
        } else {
            DomainViolation("maxAmount", ViolationRule.NOT_GREATER_THAN_FIELD, mapOf("field" to "minAmount"))
        }

    private fun rangeParams(range: IntRange) = mapOf("min" to range.first, "max" to range.last)

    private companion object {
        val CODE_FORMAT = Regex("[A-Z][A-Z0-9_]*")
        const val MAX_CODE_LENGTH = 40
        const val MAX_NAME_LENGTH = 100
        val INSTALLMENTS = 1..60
        val APR_BASIS_POINTS = 0..3600
    }
}
