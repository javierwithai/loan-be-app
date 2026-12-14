package com.javiermediavillavegas.loanapp.domain.authorization

import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [OperatorAuthorization]: only the configured ids are operators. */
class OperatorAuthorizationTest {

    private val authorization = OperatorAuthorization(setOf(1, 2))

    @Test
    fun acceptsTheFirstOperator() {
        assertThatCode { authorization.requireOperator(1) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsTheSecondOperator() {
        assertThatCode { authorization.requireOperator(2) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnIdThatIsNotAnOperator() {
        assertThatThrownBy { authorization.requireOperator(7) }.isInstanceOf(ForbiddenException::class.java)
    }

    @Test
    fun rejectsAMissingId() {
        assertThatThrownBy { authorization.requireOperator(null) }.isInstanceOf(ForbiddenException::class.java)
    }

    @Test
    fun rejectsEveryoneWhenThereAreNoOperators() {
        val nobody = OperatorAuthorization(emptySet())

        assertThatThrownBy { nobody.requireOperator(1) }.isInstanceOf(ForbiddenException::class.java)
    }
}
