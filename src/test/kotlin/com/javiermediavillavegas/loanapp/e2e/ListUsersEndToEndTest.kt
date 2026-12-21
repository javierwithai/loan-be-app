package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/**
 * End-to-end test of listing the users (spec, "Examples"): real HTTP, the real application and a real MySQL. Users are
 * registered in the order of their ids, so the newest first is the same order even when two fall in the same second.
 * The detailed cases stay in the layer tests.
 */
@EndToEndTest
class ListUsersEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val users by lazy { UserApiClient(port, contextPath) }
    private val http by lazy { PaymentPlanApiClient(port, contextPath) }

    private val olga = ANA.copy(id = OPERATOR_USER_ID, firstName = "Olga", email = "olga@example.com")

    private fun listUsers(requestingUserId: Long?) = http.get("/v1/users", requestingUserId?.toString())

    private fun idsOf(reply: PaymentPlanApiClient.Reply) = reply.json.asSequence().map { it.path("id").asLong() }.toList()

    @Test
    fun anOperatorListsTheUsersNewestFirstThemselvesIncluded() {
        users.register(olga)
        users.register(ANA)
        users.register(EVA)

        val reply = listUsers(requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(200)
        assertThat(idsOf(reply)).containsExactly(EVA.id, ANA.id, OPERATOR_USER_ID)
        assertThat(reply.json.path(1).path("email").asString()).isEqualTo("ana@example.com")
        assertThat(reply.json.path(1).path("creditLimit").asLong()).isEqualTo(150000)
    }

    @Test
    fun anOperatorGetsAnEmptyListWhenNobodyIsRegistered() {
        val reply = listUsers(requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json).isEmpty()
    }

    @Test
    fun aUserWhoIsNotAnOperatorIsNotAllowedToListTheUsers() {
        users.register(ANA)

        val reply = listUsers(requestingUserId = ANA.id)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun aRequestWithNoSignedInUserIsToldWhoItCouldNotTell() {
        val reply = listUsers(requestingUserId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-User-Id")
    }

    @Test
    fun anOperatorStillCannotSeeAnotherUserOnTheirOwn() {
        users.register(ANA)

        val reply = users.readUser(ANA.id, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(403)
    }
}
