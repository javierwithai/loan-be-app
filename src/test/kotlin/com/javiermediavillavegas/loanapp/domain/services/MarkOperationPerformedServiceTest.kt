package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.inports.MarkOperationPerformed
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [MarkOperationPerformedService], with its dependency mocked. */
class MarkOperationPerformedServiceTest {

    private val saveIdempotencyKey = mock<SaveIdempotencyKey>()
    private val service = MarkOperationPerformedService(saveIdempotencyKey)

    @Test
    fun storesTheKeyItWasGiven() {
        service.mark(MarkOperationPerformed.Input("order-1"))

        verify(saveIdempotencyKey).save(SaveIdempotencyKey.Input("order-1"))
    }

    @Test
    fun letsTheRefusalOfAKeyThatIsAlreadyStoredGoUp() {
        whenever(saveIdempotencyKey.save(SaveIdempotencyKey.Input("order-1"))).doThrow(OperationAlreadyPerformedException())

        assertThatThrownBy { service.mark(MarkOperationPerformed.Input("order-1")) }
            .isInstanceOf(OperationAlreadyPerformedException::class.java)
    }
}
