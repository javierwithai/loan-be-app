package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletResponse
import java.time.Clock
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

/** Unit test (no Spring) of [RequestLogFilter]: the line each call to the API writes. */
@Isolated
class RequestLogFilterTest {

    private val clock = mock<Clock>()
    private val filter = RequestLogFilter(clock)
    private val log = LogCapture(RequestLogFilter::class.java)
    private val request = MockHttpServletRequest("GET", "/loan-app/v1/payment-plans")
    private val response = MockHttpServletResponse()
    private val answers403 = FilterChain { _, answer -> (answer as HttpServletResponse).status = 403 }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    private fun takes25Milliseconds() {
        whenever(clock.instant())
            .thenReturn(Instant.parse("2026-12-14T10:15:30Z"), Instant.parse("2026-12-14T10:15:30.025Z"))
    }

    @Test
    fun writesTheMethodPathStatusDurationAndUser() {
        takes25Milliseconds()
        request.addHeader("Requesting-User-Id", "7")

        filter.doFilter(request, response, answers403)

        assertThat(log.lines())
            .containsExactly("INFO GET /loan-app/v1/payment-plans answered 403 in 25 ms, user 7")
    }

    @Test
    fun leavesTheQueryStringOut() {
        takes25Milliseconds()
        request.queryString = "amount=15000&status=ALL"

        filter.doFilter(request, response, answers403)

        assertThat(log.lines()).singleElement().asString().doesNotContain("amount", "status=")
    }

    @Test
    fun writesNoneWithoutARequestingUser() {
        takes25Milliseconds()

        filter.doFilter(request, response, answers403)

        assertThat(log.lines()).singleElement().asString().endsWith("user none")
    }

    @Test
    fun writesInvalidInsteadOfAHeaderThatIsNotANumber() {
        takes25Milliseconds()
        request.addHeader("Requesting-User-Id", "abc\nFAKE LINE")

        filter.doFilter(request, response, answers403)

        assertThat(log.lines()).singleElement().asString().endsWith("user invalid").doesNotContain("FAKE")
    }

    @Test
    fun writesA500WhenSomethingEscapesTheChainAndLetsItThrough() {
        takes25Milliseconds()

        assertThatThrownBy { filter.doFilter(request, response) { _, _ -> throw IllegalStateException("boom") } }
            .isInstanceOf(IllegalStateException::class.java)

        assertThat(log.lines()).singleElement().asString().contains("answered 500")
    }
}
