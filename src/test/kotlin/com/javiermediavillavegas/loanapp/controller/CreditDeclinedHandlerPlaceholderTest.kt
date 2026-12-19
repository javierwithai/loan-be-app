package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.domain.exception.CreditDeclinedException
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Placeholder of LOAN_APP-10, task 6: the handler has no answer for a declined loan yet, so its branch throws
 * [UnsupportedOperationException]. Spring logs that failure and lets the original exception reach the servlet, with no
 * response. This test exists only to be removed in task 7, when the real answer is built.
 */
@WebMvcTest(controllers = [CreditDeclinedHandlerPlaceholderTest.ThrowingController::class])
@Import(CreditDeclinedHandlerPlaceholderTest.ThrowingController::class)
class CreditDeclinedHandlerPlaceholderTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @Test
    fun aDeclinedLoanReachesTheServletUnansweredWhileTheHandlerIsAPlaceholder() {
        assertThat(mvc.get().uri("/credit-errors/declined")).failure()
            .hasRootCauseInstanceOf(CreditDeclinedException::class.java)
    }

    /** Test-only endpoint that throws the exception of a declined loan. */
    @RestController
    @RequestMapping("/credit-errors")
    class ThrowingController {

        @GetMapping("/declined")
        fun declined() {
            throw CreditDeclinedException(20, listOf(CreditDeclineReason.HasOverdueInstallment))
        }
    }
}
