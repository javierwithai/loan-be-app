package com.javiermediavillavegas.loanapp.e2e

import com.javiermediavillavegas.loanapp.e2e.UserApiClient.Companion.OPERATOR_USER_ID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of reading a user (spec, "Examples" 5 and 6): real HTTP, the real application and a real MySQL. */
@EndToEndTest
class GetUserEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { UserApiClient(port, contextPath) }

    @Test
    fun aUserReadsTheirOwnDataAmongOtherUsers() {
        api.register(BEA)
        api.register(ANA)
        api.register(EVA)

        val reply = api.readUser(ANA.id, requestingUserId = ANA.id)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.json.path("email").asString()).isEqualTo(ANA.email)
    }

    @Test
    fun anotherUserCannotReadItWhetherTheUserExistsOrNot() {
        api.register(ANA)
        val unknownUserId = 99L

        val existing = api.readUser(ANA.id, requestingUserId = EVA.id)
        val missing = api.readUser(unknownUserId, requestingUserId = EVA.id)

        assertThat(existing.status).isEqualTo(403)
        assertThat(existing.problemCode()).isEqualTo("FORBIDDEN")
        assertThat(missing.status).isEqualTo(403)
    }

    @Test
    fun anOperatorHasNoMoreAccessThanAnyoneToTheDataOfAnotherUser() {
        api.register(ANA)

        val reply = api.readUser(ANA.id, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(403)
    }

    @Test
    fun anOperatorWhoRegisteredAsAUserReadsTheirOwnData() {
        api.register(BEA.copy(id = OPERATOR_USER_ID))

        val reply = api.readUser(OPERATOR_USER_ID, requestingUserId = OPERATOR_USER_ID)

        assertThat(reply.status).isEqualTo(200)
    }

    @Test
    fun aUserWhoIsNotRegisteredIsNotFoundEvenWhenThereAreOthers() {
        api.register(ANA)
        api.register(EVA)

        val reply = api.readUser(BEA.id, requestingUserId = BEA.id)

        assertThat(reply.status).isEqualTo(404)
        assertThat(reply.problemCode()).isEqualTo("USER_NOT_FOUND")
    }

    @Test
    fun withoutTheUserHeaderTheRequestIsRejected() {
        val reply = api.readUser(ANA.id, requestingUserId = null)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("Requesting-User-Id")
    }
}
