package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of registering a merchant (spec, "Examples" 7): real HTTP, the real application and a real MySQL. */
@EndToEndTest
class RegisterMerchantEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { UserApiClient(port, contextPath) }

    @Test
    fun anOperatorRegistersAMerchantAndCanReadItFromItsLocation() {
        val created = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "book-store")

        assertThat(created.status).isEqualTo(201)
        assertThat(created.json.path("name").asString()).isEqualTo(BOOK_STORE.name)
        val id = created.json.path("id").asLong()
        assertThat(created.location).isEqualTo("$contextPath/v1/merchants/$id")

        val read = api.readByLocation(created.location!!, OPERATOR_USER_ID)

        assertThat(read.status).isEqualTo(200)
        assertThat(read.json).isEqualTo(created.json)
    }

    @Test
    fun twoMerchantsCanHaveTheSameNameAndEachHasItsOwnId() {
        val first = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "book-store-1")
        val second = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "book-store-2")

        assertThat(second.status).isEqualTo(201)
        assertThat(second.json.path("id").asLong()).isNotEqualTo(first.json.path("id").asLong())
    }

    @Test
    fun aBlankNameOrOneWithAnEmojiIsRefused() {
        val blank = api.registerMerchant(BOOK_STORE.copy(name = " "), OPERATOR_USER_ID, idempotencyKey = "blank-name")
        val emoji = api.registerMerchant(BOOK_STORE.copy(name = "Books 📚"), OPERATOR_USER_ID, idempotencyKey = "emoji-name")

        assertThat(blank.status).isEqualTo(400)
        assertThat(blank.errorCodes()).containsExactly("BLANK")
        assertThat(emoji.status).isEqualTo(400)
        assertThat(emoji.errorCodes()).containsExactly("HAS_EMOJI")
    }

    @Test
    fun aCallerWhoIsNotAnOperatorCannotRegisterAndNothingIsStored() {
        val reply = api.registerMerchant(BOOK_STORE, requestingUserId = ANA.id, idempotencyKey = "book-store")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
        assertThat(api.readMerchant(merchantId = 1, requestingUserId = OPERATOR_USER_ID).status).isEqualTo(404)
    }
}
