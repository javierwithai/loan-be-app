package com.javiermediavillavegas.loanapp.repository.paymentplan

import com.javiermediavillavegas.loanapp.domain.model.PaymentPlanValues
import com.javiermediavillavegas.loanapp.domain.model.PlanFrequency
import org.springframework.jdbc.core.JdbcTemplate

/** The values of the `PAY_IN_4` plan of the spec, with the code changed when a test needs another one. */
fun payIn4Values(code: String = "PAY_IN_4") =
    PaymentPlanValues(code, "Pay in 4", 4, PlanFrequency.BIWEEKLY, 0, 5000, 100000)

/** Inserts a plan straight into the table, with the given status, and answers its id. */
fun insertPaymentPlan(jdbc: JdbcTemplate, code: String, status: String = "ACTIVE"): Long {
    jdbc.update(
        "INSERT INTO payment_plan (code, name, installments, frequency, apr_basis_points, min_amount, max_amount, " +
            "status, created_at) VALUES (?, 'Pay in 4', 4, 'BIWEEKLY', 0, 5000, 100000, ?, '2026-12-14 10:15:30')",
        code, status,
    )
    return jdbc.queryForObject("SELECT id FROM payment_plan WHERE code = ?", Long::class.java, code)!!
}
