package com.javiermediavillavegas.loanapp.domain.exception

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the small domain exceptions of payment plans: the data they carry and their messages (for the logs). */
class PaymentPlanExceptionsTest {

    @Test
    fun forbiddenSaysTheCallerIsNotAllowed() {
        assertThat(ForbiddenException())
            .hasMessage("The requesting user is not allowed to perform this operation.")
    }

    @Test
    fun notFoundCarriesThePlanId() {
        assertThat(PaymentPlanNotFoundException(99).planId).isEqualTo(99)
    }

    @Test
    fun notFoundSaysWhichPlanDoesNotExist() {
        assertThat(PaymentPlanNotFoundException(99)).hasMessage("Payment plan 99 does not exist.")
    }

    @Test
    fun codeAlreadyExistsCarriesTheCode() {
        assertThat(PaymentPlanCodeAlreadyExistsException("PAY_IN_4").code).isEqualTo("PAY_IN_4")
    }

    @Test
    fun codeAlreadyExistsSaysWhichCodeIsTaken() {
        assertThat(PaymentPlanCodeAlreadyExistsException("PAY_IN_4"))
            .hasMessage("A payment plan with code PAY_IN_4 already exists.")
    }
}
