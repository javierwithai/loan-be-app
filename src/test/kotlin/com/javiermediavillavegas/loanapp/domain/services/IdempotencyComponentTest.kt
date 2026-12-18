package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.services.inports.CheckOperationNotPerformed
import com.javiermediavillavegas.loanapp.domain.services.inports.MarkOperationPerformed
import com.javiermediavillavegas.loanapp.domain.validators.IdempotencyKeyValidator
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

/** Unit test (no Spring) of [IdempotencyComponent]: each of its operations calls the piece it puts together. */
class IdempotencyComponentTest {

    private val keyValidator = mock<IdempotencyKeyValidator>()
    private val checkOperationNotPerformed = mock<CheckOperationNotPerformed>()
    private val markOperationPerformed = mock<MarkOperationPerformed>()
    private val component = IdempotencyComponent(keyValidator, checkOperationNotPerformed, markOperationPerformed)

    @Test
    fun givingTheProblemsOfAKeyCallsTheKeyValidator() {
        component.violations("order-1")

        verify(keyValidator).violations("order-1")
    }

    @Test
    fun requiringThatAKeyWasNotUsedCallsTheCheck() {
        component.requireNotPerformed("order-1")

        verify(checkOperationNotPerformed).check(CheckOperationNotPerformed.Input("order-1"))
    }

    @Test
    fun markingAKeyCallsTheMark() {
        component.markPerformed("order-1")

        verify(markOperationPerformed).mark(MarkOperationPerformed.Input("order-1"))
    }
}
