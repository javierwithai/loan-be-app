package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.services.inports.GetMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [GetMerchantService], with its dependencies mocked. */
class GetMerchantServiceTest {

    private val bookStore = Merchant(5, "Book Store", Instant.parse("2026-12-17T10:15:30Z"))

    private val findMerchant = mock<FindMerchant>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val service = GetMerchantService(findMerchant, operatorAuthorization)

    @Test
    fun answersTheMerchantToAnOperator() {
        whenever(findMerchant.find(FindMerchant.Input(5))).thenReturn(FindMerchant.Output(bookStore))

        val output = service.get(GetMerchant.Input(requestingUserId = 1, merchantId = 5))

        assertThat(output.merchant).isEqualTo(bookStore)
    }

    @Test
    fun doesNotLookForTheMerchantWhenTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.get(GetMerchant.Input(requestingUserId = 20, merchantId = 5)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(findMerchant)
    }

    @Test
    fun saysThatAMerchantThatDoesNotExistWasNotFound() {
        whenever(findMerchant.find(FindMerchant.Input(99))).thenReturn(FindMerchant.Output(null))

        assertThatThrownBy { service.get(GetMerchant.Input(requestingUserId = 1, merchantId = 99)) }
            .isInstanceOf(MerchantNotFoundException::class.java)
            .hasMessage("Merchant 99 does not exist.")
    }
}
