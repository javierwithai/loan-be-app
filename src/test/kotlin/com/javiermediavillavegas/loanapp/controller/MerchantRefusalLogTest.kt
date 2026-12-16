package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal about a merchant. */
@Isolated
class MerchantRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("GET", "/loan-app/v1/merchants/99")
        .apply { addHeader("Requesting-User-Id", "7") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    // TODO(2026-12-16, Javier) LOAN_APP-7: the handler answers these in Controller (task 12); then nothing is caught.
    private fun lineFor(exception: DomainException): List<String> {
        runCatching { handler.domainException(exception, request) }
        return log.lines()
    }

    private fun refused(reason: String) = "WARN Refused GET /loan-app/v1/merchants/99: $reason, user 7"

    @Test
    fun saysWhichMerchantWasNotFound() {
        assertThat(lineFor(MerchantNotFoundException(99))).containsExactly(refused("MERCHANT_NOT_FOUND, merchant 99"))
    }

    @Test
    fun isNotAnsweredUntilTheControllerIsBuilt() {
        assertThatThrownBy { handler.domainException(MerchantNotFoundException(99), request) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
