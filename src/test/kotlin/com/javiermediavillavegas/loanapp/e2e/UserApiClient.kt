package com.javiermediavillavegas.loanapp.e2e

import org.springframework.http.HttpMethod

/**
 * What an end-to-end test needs to talk to the running application about users and merchants. It uses
 * [PaymentPlanApiClient] for the HTTP, so an answer is never turned into an exception. Who is calling is always given.
 */
class UserApiClient(port: Int, private val contextPath: String) {

    private val http = PaymentPlanApiClient(port, contextPath)

    /** The login application registers a user: no user header, the id is in the body. */
    fun register(user: TestUser) = http.send(HttpMethod.POST, "/v1/users", user.json())

    /** The login application registers a user and leaves the id to the service: the body has none ([TestUser.id] is not sent). */
    fun registerWithoutId(user: TestUser) = http.send(HttpMethod.POST, "/v1/users", user.jsonWithoutId())

    /** Reads a user as [requestingUserId] (`null` sends no header). */
    fun readUser(userId: Long, requestingUserId: Long?) =
        http.send(HttpMethod.GET, "/v1/users/$userId", userId = requestingUserId?.toString())

    /** Registers a merchant as [requestingUserId] with [idempotencyKey] (`null` sends no header in either case). */
    fun registerMerchant(merchant: TestMerchant, requestingUserId: Long?, idempotencyKey: String?) =
        http.send(HttpMethod.POST, "/v1/merchants", merchant.json(), requestingUserId?.toString(), idempotencyKey)

    /** Reads a merchant as [requestingUserId] (`null` sends no header). */
    fun readMerchant(merchantId: Long, requestingUserId: Long?) =
        http.send(HttpMethod.GET, "/v1/merchants/$merchantId", userId = requestingUserId?.toString())

    /** Reads whatever a `Location` header points to, as [requestingUserId]. */
    fun readByLocation(location: String, requestingUserId: Long) =
        http.send(HttpMethod.GET, location.removePrefix(contextPath), userId = requestingUserId.toString())

    companion object {
        /** The user the `local` profile lists as an operator (`app.authorization.operator-ids`). */
        const val OPERATOR_USER_ID = 1L
    }
}
