package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.inports.CheckOperationNotPerformed
import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [CheckOperationNotPerformedService], with its dependency mocked. */
class CheckOperationNotPerformedServiceTest {

    private val findIdempotencyKey = mock<FindIdempotencyKey>()
    private val service = CheckOperationNotPerformedService(findIdempotencyKey)

    @Test
    fun letsTheOperationGoOnWhenTheKeyWasNotUsed() {
        whenever(findIdempotencyKey.find(FindIdempotencyKey.Input("order-1"))).thenReturn(FindIdempotencyKey.Output(false))

        assertThatCode { service.check(CheckOperationNotPerformed.Input("order-1")) }.doesNotThrowAnyException()
    }

    @Test
    fun saysThatTheOperationWasAlreadyPerformedWhenTheKeyWasUsed() {
        whenever(findIdempotencyKey.find(FindIdempotencyKey.Input("order-1"))).thenReturn(FindIdempotencyKey.Output(true))

        assertThatThrownBy { service.check(CheckOperationNotPerformed.Input("order-1")) }
            .isInstanceOf(OperationAlreadyPerformedException::class.java)
    }

    @Test
    fun onlyTheKeyItWasGivenIsLookedFor() {
        whenever(findIdempotencyKey.find(FindIdempotencyKey.Input("order-1"))).thenReturn(FindIdempotencyKey.Output(true))
        whenever(findIdempotencyKey.find(FindIdempotencyKey.Input("order-2"))).thenReturn(FindIdempotencyKey.Output(false))

        assertThatCode { service.check(CheckOperationNotPerformed.Input("order-2")) }.doesNotThrowAnyException()
    }
}
