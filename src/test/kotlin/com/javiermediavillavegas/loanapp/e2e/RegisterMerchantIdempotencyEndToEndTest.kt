package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/**
 * End-to-end test of registering a merchant once for each request key (spec, "Examples"): real HTTP, the real
 * application and a real MySQL.
 */
@EndToEndTest
class RegisterMerchantIdempotencyEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { UserApiClient(port, contextPath) }

    private fun registerBookStore(key: String): Long =
        api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = key).json.path("id").asLong()

    private fun merchantExists(merchantId: Long) =
        api.readMerchant(merchantId, requestingUserId = OPERATOR_USER_ID).status == 200

    @Test
    fun aRetryWithTheSameKeyIsToldTheOperationWasAlreadyPerformedAndRegistersNothing() {
        val id = registerBookStore("order-1")

        val retry = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "order-1")

        assertThat(retry.status).isEqualTo(409)
        assertThat(retry.problemCode()).isEqualTo("OPERATION_ALREADY_PERFORMED")
        assertThat(retry.json.path("detail").asString()).isEqualTo("The operation has already been performed.")
        assertThat(merchantExists(id)).isTrue()
        assertThat(merchantExists(id + 1)).isFalse()
    }

    @Test
    fun aDifferentMerchantWithTheSameKeyIsAlsoToldTheOperationWasAlreadyPerformed() {
        val id = registerBookStore("order-1")

        val reply = api.registerMerchant(BOOK_STORE.copy(name = "Pen Shop"), OPERATOR_USER_ID, idempotencyKey = "order-1")

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("OPERATION_ALREADY_PERFORMED")
        assertThat(merchantExists(id + 1)).isFalse()
    }

    @Test
    fun aRequestThatWasRefusedKeepsNoKeyAndTheKeyCanBeUsedAgain() {
        val refused = api.registerMerchant(BOOK_STORE.copy(name = " "), OPERATOR_USER_ID, idempotencyKey = "order-2")

        val registered = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "order-2")

        assertThat(refused.status).isEqualTo(400)
        assertThat(refused.errorCodes()).containsExactly("BLANK")
        assertThat(registered.status).isEqualTo(201)
    }

    @Test
    fun aMissingKeyIsAskedFor() {
        val reply = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Idempotency-Key")
        assertThat(reply.errorCodes()).containsExactly("REQUIRED")
        assertThat(reply.json.path("errors").path(0).path("message").asString()).isEqualTo("Send a request key.")
    }

    @Test
    fun aBlankKeyIsAskedFor() {
        val reply = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = " ")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Idempotency-Key")
        assertThat(reply.errorCodes()).containsExactly("BLANK")
        assertThat(reply.json.path("errors").path(0).path("message").asString()).isEqualTo("Send a request key.")
    }

    @Test
    fun aKeyOf65CharactersIsTooLong() {
        val reply = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "a".repeat(65))

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Idempotency-Key")
        assertThat(reply.errorCodes()).containsExactly("TOO_LONG")
        assertThat(reply.json.path("errors").path(0).path("message").asString())
            .isEqualTo("The request key can have at most 64 characters.")
    }

    @Test
    fun aKeyOf64CharactersIsAccepted() {
        val reply = api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = "a".repeat(64))

        assertThat(reply.status).isEqualTo(201)
    }

    @Test
    fun aCallerWhoIsNotAnOperatorIsToldTheyAreNotAllowedEvenWithAKeyThatWasUsed() {
        registerBookStore("order-1")

        val reply = api.registerMerchant(BOOK_STORE, requestingUserId = ANA.id, idempotencyKey = "order-1")

        assertThat(reply.status).isEqualTo(403)
        assertThat(reply.problemCode()).isEqualTo("FORBIDDEN")
    }

    @Test
    fun aKeyThatWasUsedWithABlankNameIsToldTheNameProblemAndNotThatTheOperationWasPerformed() {
        registerBookStore("order-1")

        val reply = api.registerMerchant(BOOK_STORE.copy(name = " "), OPERATOR_USER_ID, idempotencyKey = "order-1")

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorCodes()).containsExactly("BLANK")
    }

    @Test
    fun aMissingKeyIsToldBeforeABlankName() {
        val reply = api.registerMerchant(BOOK_STORE.copy(name = " "), OPERATOR_USER_ID, idempotencyKey = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Idempotency-Key")
    }

    @Test
    fun theProblemsOfTheNameAndOfTheKeyAreToldTogether() {
        val reply = api.registerMerchant(BOOK_STORE.copy(name = " "), OPERATOR_USER_ID, idempotencyKey = "a".repeat(65))

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("name", "Idempotency-Key")
        assertThat(reply.errorCodes()).containsExactly("BLANK", "TOO_LONG")
    }

    @Test
    fun ofTwoRequestsWithTheSameKeyAtTheSameTimeOneRegistersAndTheOtherIsToldItWasAlreadyPerformed() {
        val replies = registerAtTheSameTime("order-3")

        val registered = replies.single { it.status == 201 }
        val refused = replies.single { it.status == 409 }
        val id = registered.json.path("id").asLong()
        assertThat(refused.problemCode()).isEqualTo("OPERATION_ALREADY_PERFORMED")
        assertThat(merchantExists(id - 1)).isFalse()
        assertThat(merchantExists(id + 1)).isFalse()
    }

    private fun registerAtTheSameTime(key: String): List<PaymentPlanApiClient.Reply> {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)
        return try {
            List(2) {
                executor.submit<PaymentPlanApiClient.Reply> {
                    barrier.await()
                    api.registerMerchant(BOOK_STORE, OPERATOR_USER_ID, idempotencyKey = key)
                }
            }.map { it.get() }
        } finally {
            executor.shutdown()
        }
    }
}
