package com.javiermediavillavegas.loanapp.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of the status that the codes about users are answered with. */
class ProblemCodeUserTest {

    @Test
    fun aUserThatDoesNotExistIsNotFound() {
        assertThat(ProblemCode.USER_NOT_FOUND.status.value()).isEqualTo(404)
    }

    @Test
    fun aUserRegisteredTwiceIsAConflict() {
        assertThat(ProblemCode.USER_ALREADY_REGISTERED.status.value()).isEqualTo(409)
    }

    @Test
    fun aTakenEmailIsAConflict() {
        assertThat(ProblemCode.EMAIL_ALREADY_REGISTERED.status.value()).isEqualTo(409)
    }
}
