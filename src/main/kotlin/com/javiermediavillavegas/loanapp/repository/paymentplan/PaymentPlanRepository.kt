package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlan
import com.javiermediavillavegas.loanapp.domain.services.outports.FindPaymentPlans
import com.javiermediavillavegas.loanapp.domain.services.outports.MarkPaymentPlanRetired
import com.javiermediavillavegas.loanapp.domain.services.outports.SavePaymentPlan
import org.springframework.stereotype.Repository

/** Stores and finds payment plans in the database. */
@Repository
class PaymentPlanRepository : SavePaymentPlan, FindPaymentPlan, FindPaymentPlans, MarkPaymentPlanRetired {

    override fun save(input: SavePaymentPlan.Input): SavePaymentPlan.Output {
        // TODO(2026-12-14, Javier) LOAN_APP-2: implemented in Repositories
        throw UnsupportedOperationException()
    }

    override fun find(input: FindPaymentPlan.Input): FindPaymentPlan.Output {
        // TODO(2026-12-14, Javier) LOAN_APP-2: implemented in Repositories
        throw UnsupportedOperationException()
    }

    override fun find(input: FindPaymentPlans.Input): FindPaymentPlans.Output {
        // TODO(2026-12-14, Javier) LOAN_APP-2: implemented in Repositories
        throw UnsupportedOperationException()
    }

    override fun markRetired(input: MarkPaymentPlanRetired.Input): MarkPaymentPlanRetired.Output {
        // TODO(2026-12-14, Javier) LOAN_APP-2: implemented in Repositories
        throw UnsupportedOperationException()
    }
}
