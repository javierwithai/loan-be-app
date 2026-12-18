package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.LoanNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal about a loan. */
@Isolated
class LoanRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("GET", "/loan-app/v1/users/20/loans/99")
        .apply { addHeader("Requesting-User-Id", "20") }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun saysWhichLoanWasNotFound() {
        handler.domainException(LoanNotFoundException(99), request)

        assertThat(log.lines())
            .containsExactly("WARN Refused GET /loan-app/v1/users/20/loans/99: LOAN_NOT_FOUND, loan 99, user 20")
    }
}
