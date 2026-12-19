package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionQuery
import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionResponse
import com.javiermediavillavegas.loanapp.controller.dto.CreditReasonResponse
import com.javiermediavillavegas.loanapp.domain.model.CreditDeclineReason
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [CreditDecisionAdapter]: the query into the domain's values, the decision into the response. */
class CreditDecisionAdapterTest {

    private val adapter = CreditDecisionAdapter()

    @Test
    fun theValuesHaveTheAmountOfTheQuery() {
        assertThat(adapter.toValues(CreditDecisionQuery(10000))).isEqualTo(CreditDecisionValues(10000))
    }

    @Test
    fun anApprovedDecisionHasNoReasons() {
        val response = adapter.toResponse(CreditDecision(userId = 20, amount = 10000, reasons = emptyList()))

        assertThat(response).isEqualTo(CreditDecisionResponse(20, 10000, "APPROVED", emptyList()))
    }

    @Test
    fun aDeclinedDecisionHasItsReasonsInOrderWithTheirWords() {
        val declined = CreditDecision(
            userId = 20,
            amount = 10000,
            reasons = listOf(CreditDeclineReason.HasOverdueInstallment, CreditDeclineReason.TooManyActiveLoans(3)),
        )

        val response = adapter.toResponse(declined)

        assertThat(response.result).isEqualTo("DECLINED")
        assertThat(response.reasons).containsExactly(
            CreditReasonResponse("HAS_OVERDUE_INSTALLMENT", emptyMap(), "You have an installment that is overdue."),
            CreditReasonResponse(
                "TOO_MANY_ACTIVE_LOANS",
                mapOf("maxActiveLoans" to 3),
                "You already have 3 active loans, the most allowed.",
            ),
        )
    }
}
