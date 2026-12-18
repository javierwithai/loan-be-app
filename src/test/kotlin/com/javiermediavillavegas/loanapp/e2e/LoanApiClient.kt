package com.javiermediavillavegas.loanapp.e2e

import org.springframework.http.HttpMethod

/**
 * What an end-to-end test needs to talk to the running application about loans. It uses [PaymentPlanApiClient] for the
 * HTTP, so an answer is never turned into an exception. Who is calling is always given.
 */
class LoanApiClient(port: Int, contextPath: String) {

    private val http = PaymentPlanApiClient(port, contextPath)

    /**
     * Takes a loan for [userId] as [requestingUserId] with [idempotencyKey] (`null` sends no header in either case).
     */
    fun create(userId: Long, body: String, requestingUserId: Long?, idempotencyKey: String?) =
        http.send(HttpMethod.POST, "/v1/users/$userId/loans", body, requestingUserId?.toString(), idempotencyKey)

    companion object {
        /** The JSON to take a loan. A start date of `null` leaves it out, so the loan starts today. */
        fun loanJson(merchantId: Long, amount: Long, plan: String, startDate: String? = null) =
            if (startDate == null) {
                """{ "merchantId": $merchantId, "amount": $amount, "plan": "$plan" }"""
            } else {
                """{ "merchantId": $merchantId, "amount": $amount, "plan": "$plan", "startDate": "$startDate" }"""
            }
    }
}
