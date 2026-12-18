package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of reading a merchant (spec, "Examples" 7): real HTTP, the real application and a real MySQL. */
@EndToEndTest
class GetMerchantEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { UserApiClient(port, contextPath) }

    @Test
    fun anOperatorReadsTheMerchantAskedForAmongOthers() {
        api.registerMerchant(TOY_STORE, OPERATOR_USER_ID, idempotencyKey = "toy-store")
        val id = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "book-store").json.path("id").asLong()
        api.registerMerchant(BIKE_STORE, OPERATOR_USER_ID, idempotencyKey = "bike-store")

        val reply = api.readMerchant(id, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("name").asString()).isEqualTo(BOOK_STORE.name)
    }

    @Test
    fun aMerchantThatDoesNotExistIsNotFoundEvenWhenThereAreOthers() {
        val ids = listOf(TOY_STORE, BOOK_STORE)
            .map { api.registerMerchant(it, OPERATOR_USER_ID, idempotencyKey = it.name).json.path("id").asLong() }
        val unknownMerchantId = ids.max() + 1

        val reply = api.readMerchant(unknownMerchantId, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("MERCHANT_NOT_FOUND")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCannotReadAMerchant() {
        api.registerMerchant(TOY_STORE, OPERATOR_USER_ID, idempotencyKey = "toy-store")
        val id = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "book-store").json.path("id").asLong()

        val reply = api.readMerchant(id, requestingUserId = ANA.id)

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }
}
