package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import com.javiermediavillavegas.loanapp.domain.validators.MerchantValidator
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [RegisterMerchantService], with its dependencies mocked. */
@Isolated
class RegisterMerchantServiceTest {

    private val now = Instant.parse("2026-12-17T10:15:30Z")
    private val values = MerchantValues("Book Store")
    private val bookStore = Merchant(5, "Book Store", now)

    private val saveMerchant = mock<SaveMerchant>()
    private val operatorAuthorization = mock<OperatorAuthorization>()
    private val merchantValidator = mock<MerchantValidator>()
    private val service = RegisterMerchantService(
        saveMerchant,
        operatorAuthorization,
        merchantValidator,
        Clock.fixed(now, ZoneOffset.UTC),
    )
    private val log = LogCapture(RegisterMerchantService::class.java)

    private val input = RegisterMerchant.Input(requestingUserId = 1, values = values)

    @BeforeEach
    fun savingWorks() {
        whenever(saveMerchant.save(SaveMerchant.Input(values, now))).thenReturn(SaveMerchant.Output(bookStore))
    }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun checksTheCallerIsAnOperatorThenValidatesThenSaves() {
        service.register(input)

        inOrder(operatorAuthorization, merchantValidator, saveMerchant) {
            verify(operatorAuthorization).requireOperator(1)
            verify(merchantValidator).validate(values)
            verify(saveMerchant).save(SaveMerchant.Input(values, now))
        }
    }

    @Test
    fun answersTheMerchantThatWasSaved() {
        val output = service.register(input)

        assertThat(output.merchant).isEqualTo(bookStore)
    }

    @Test
    fun doesNotValidateOrSaveWhenTheCallerIsNotAnOperator() {
        whenever(operatorAuthorization.requireOperator(20)).doThrow(ForbiddenException())

        assertThatThrownBy { service.register(RegisterMerchant.Input(20, values)) }
            .isInstanceOf(ForbiddenException::class.java)

        verifyNoInteractions(merchantValidator, saveMerchant)
        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun doesNotSaveAMerchantWhoseValuesAreNotValid() {
        val violations = listOf(DomainViolation("name", ViolationRule.BLANK))
        whenever(merchantValidator.validate(values))
            .doThrow(ValidationFailedException(Subject.MERCHANT, violations))

        assertThatThrownBy { service.register(input) }.isInstanceOf(ValidationFailedException::class.java)

        verifyNoInteractions(saveMerchant)
    }

    @Test
    fun logsTheRegistrationWithTheIdsAndNoName() {
        service.register(input)

        assertThat(log.lines()).containsExactly("INFO Merchant 5 registered by user 1")
    }
}
