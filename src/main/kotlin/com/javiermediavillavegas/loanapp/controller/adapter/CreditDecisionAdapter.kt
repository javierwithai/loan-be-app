package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.CreditReasonMessages
import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionQuery
import com.javiermediavillavegas.loanapp.controller.dto.CreditDecisionResponse
import com.javiermediavillavegas.loanapp.domain.model.CreditDecision
import com.javiermediavillavegas.loanapp.domain.model.CreditDecisionValues
import org.springframework.stereotype.Component

/** Turns the query of a credit decision into the domain's values, and the domain's decision into the response. */
@Component
class CreditDecisionAdapter {

    fun toValues(query: CreditDecisionQuery): CreditDecisionValues = CreditDecisionValues(query.amount)

    fun toResponse(decision: CreditDecision): CreditDecisionResponse =
        CreditDecisionResponse(
            userId = decision.userId,
            amount = decision.amount,
            result = decision.result.name,
            reasons = decision.reasons.map(CreditReasonMessages::of),
        )
}
