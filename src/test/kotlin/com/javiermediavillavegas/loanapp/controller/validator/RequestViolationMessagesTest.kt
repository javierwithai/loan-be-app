package com.javiermediavillavegas.loanapp.controller.validator

import com.javiermediavillavegas.loanapp.controller.validator.FieldViolation.Code
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the sentences for a field that belongs to no resource. */
class RequestViolationMessagesTest {

    @Test
    fun aLimitWithoutASentenceOfItsOwnSaysTheMinimumOrTheMaximum() {
        val atLeast = FieldViolation(Subject.REQUEST, "lines", Code.AT_LEAST, mapOf("min" to 1))
        val atMost = FieldViolation(Subject.REQUEST, "lines", Code.AT_MOST, mapOf("max" to 9))

        assertThat(atLeast.message).isEqualTo("The lines must be at least 1.")
        assertThat(atMost.message).isEqualTo("The lines must be at most 9.")
    }
}
