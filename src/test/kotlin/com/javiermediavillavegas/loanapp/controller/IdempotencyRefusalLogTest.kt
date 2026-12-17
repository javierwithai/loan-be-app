package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal about a request key. */
@Isolated
class IdempotencyRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/merchants")
        .apply { addHeader("Requesting-User-Id", "7") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    // TODO(2026-12-17, Javier) LOAN_APP-8: the handler answers this in Merchants (task 9); then nothing is caught.
    private fun lineFor(exception: DomainException): List<String> {
        runCatching { handler.domainException(exception, request) }
        return log.lines()
    }

    @Test
    fun saysThatTheOperationWasAlreadyPerformedWithoutWritingTheKey() {
        assertThat(lineFor(OperationAlreadyPerformedException()))
            .containsExactly("WARN Refused POST /loan-app/v1/merchants: OPERATION_ALREADY_PERFORMED, user 7")
    }

    @Test
    fun isNotAnsweredUntilTheMerchantsAreBuilt() {
        assertThatThrownBy { handler.domainException(OperationAlreadyPerformedException(), request) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
