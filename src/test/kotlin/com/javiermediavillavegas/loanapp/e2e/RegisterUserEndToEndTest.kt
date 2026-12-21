package com.javiermediavillavegas.loanapp.e2e

import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.test.web.server.LocalServerPort

/** End-to-end test of registering a user (spec, "Examples" 1 to 4): real HTTP, the real application and a real MySQL. */
@EndToEndTest
@ExtendWith(OutputCaptureExtension::class)
class RegisterUserEndToEndTest {

    @LocalServerPort
    private var port: Int = 0

    @Value("\${server.servlet.context-path}")
    private lateinit var contextPath: String

    private val api by lazy { UserApiClient(port, contextPath) }

    @Test
    fun theLoginApplicationRegistersAUserWhoThenReadsTheirOwnData() {
        val created = api.register(ANA)

        assertThat(created.status).isEqualTo(201)
        assertThat(created.location).isEqualTo("$contextPath/v1/users/${ANA.id}")
        assertThat(created.json.path("firstName").asString()).isEqualTo(ANA.firstName)
        assertThat(created.json.path("creditLimit").asLong()).isEqualTo(150_000)
        assertThat(created.json.path("createdAt").asString()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z")

        val read = api.readUser(ANA.id, requestingUserId = ANA.id)

        assertThat(read.status).isEqualTo(200)
        assertThat(read.json).isEqualTo(created.json)
    }

    @Test
    fun invalidValuesAreAllReportedAtOnceAndNothingIsStored() {
        val invalid = ANA.copy(firstName = " ", lastName = "a".repeat(101), age = "16", email = "ana")

        val reply = api.register(invalid)

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("firstName", "lastName", "age", "email")
        assertThat(api.readUser(ANA.id, requestingUserId = ANA.id).status).isEqualTo(404)
    }

    @Test
    fun emojisAreRefusedInNamesAndEmails() {
        val reply = api.register(ANA.copy(firstName = "Ana 😀", email = "ana😀@example.com"))

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("firstName", "email")
        assertThat(reply.errorCodes()).containsOnly("HAS_EMOJI")
    }

    @Test
    fun anAgeWithDecimalsIsRefused() {
        val reply = api.register(ANA.copy(age = "18.5"))

        assertThat(reply.status).isEqualTo(400)
        assertThat(reply.errorFields()).containsExactly("age")
    }

    @Test
    fun aUserCannotBeRegisteredTwiceAndTheFirstIsNotOverwritten() {
        api.register(ANA)

        val reply = api.register(BEA.copy(id = ANA.id))

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("USER_ALREADY_REGISTERED")
        assertThat(api.readUser(ANA.id, requestingUserId = ANA.id).json.path("firstName").asString())
            .isEqualTo(ANA.firstName)
    }

    @Test
    fun anEmailThatDiffersOnlyInCapitalsIsTaken() {
        api.register(ANA)

        val reply = api.register(EVA.copy(email = "ANA@Example.com"))

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("EMAIL_ALREADY_REGISTERED")
        assertThat(api.readUser(EVA.id, requestingUserId = EVA.id).status).isEqualTo(404)
    }

    @Test
    fun anEmailThatDiffersInAnAccentIsAnotherEmail() {
        api.register(ANA.copy(email = "jose@example.com"))

        val reply = api.register(EVA.copy(email = "josé@example.com"))

        assertThat(reply.status).isEqualTo(201)
    }

    @Test
    fun theIdIsToldBeforeTheEmailWhenBothAreTaken() {
        api.register(ANA)

        val reply = api.register(ANA)

        assertThat(reply.problemCode()).isEqualTo("USER_ALREADY_REGISTERED")
    }

    @Test
    fun ofTwoRegistrationsOfTheSameIdAtTheSameTimeOneWins() {
        val replies = registerAtTheSameTime(ANA, BEA.copy(id = ANA.id))

        assertThat(replies.map { it.status }).containsExactlyInAnyOrder(201, 409)
        assertThat(replies.single { it.status == 409 }.problemCode()).isEqualTo("USER_ALREADY_REGISTERED")
    }

    @Test
    fun ofTwoRegistrationsWithTheSameEmailAtTheSameTimeOneWins() {
        val replies = registerAtTheSameTime(ANA, EVA.copy(email = ANA.email))

        assertThat(replies.map { it.status }).containsExactlyInAnyOrder(201, 409)
        assertThat(replies.single { it.status == 409 }.problemCode()).isEqualTo("EMAIL_ALREADY_REGISTERED")
    }

    @Test
    fun theLogsHaveNeitherTheEmailNorTheNameOfAUser(output: CapturedOutput) {
        api.register(ANA.copy(firstName = "Zacarias", email = "secret@example.com"))
        api.register(EVA.copy(firstName = "Zacarias", email = "secret@example.com"))

        assertThat(output.out)
            .contains("User ${ANA.id} registered")
            .doesNotContain("secret@example.com")
            .doesNotContain("Zacarias")
    }

    @Test
    fun aUserWithoutAnIdGetsTheFirstOneAbove500AndThenReadsTheirOwnData() {
        val created = api.registerWithoutId(ANA)

        assertThat(created.status).isEqualTo(201)
        assertThat(created.json.path("id").asLong()).isEqualTo(501)
        assertThat(created.location).isEqualTo("$contextPath/v1/users/501")
        assertThat(api.readUser(501, requestingUserId = 501).json).isEqualTo(created.json)
    }

    @Test
    fun usersWithoutAnIdGetTheNextIdEachTime() {
        val ids = listOf(ANA, BEA, EVA).map { api.registerWithoutId(it).json.path("id").asLong() }

        assertThat(ids).containsExactly(501L, 502L, 503L)
    }

    @Test
    fun aUserWithoutAnIdSkipsTheIdsBelow500EvenWhenOneOfThemIsTheOnlyUser() {
        api.register(ANA.copy(id = 20))

        val reply = api.registerWithoutId(BEA)

        assertThat(reply.json.path("id").asLong()).isEqualTo(501)
    }

    @Test
    fun aUserWithoutAnIdGetsTheIdAfterTheHighestOneGiven() {
        api.register(ANA.copy(id = 900))

        val reply = api.registerWithoutId(BEA)

        assertThat(reply.json.path("id").asLong()).isEqualTo(901)
    }

    @Test
    fun aGivenIdBelow500IsSavedAsItIsAndDoesNotMoveTheCounter() {
        val given = api.register(ANA.copy(id = 7))
        val assigned = api.registerWithoutId(BEA)

        assertThat(given.json.path("id").asLong()).isEqualTo(7)
        assertThat(assigned.json.path("id").asLong()).isEqualTo(501)
    }

    @Test
    fun aGivenIdThatWasAssignedBeforeIsRefused() {
        api.registerWithoutId(ANA)

        val reply = api.register(BEA.copy(id = 501))

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("USER_ALREADY_REGISTERED")
    }

    @Test
    fun aUserWithoutAnIdWhoseEmailIsTakenIsRefusedAndSkipsNothingForTheNextOneToNotice() {
        api.register(ANA.copy(id = 20))

        val reply = api.registerWithoutId(EVA.copy(email = ANA.email))

        assertThat(reply.status).isEqualTo(409)
        assertThat(reply.problemCode()).isEqualTo("EMAIL_ALREADY_REGISTERED")
    }

    @Test
    fun twoUsersWithoutAnIdRegisteredAtTheSameTimeGetDifferentIds() {
        val replies = registerAtTheSameTime(ANA, BEA, withId = false)

        assertThat(replies.map { it.status }).containsOnly(201)
        assertThat(replies.map { it.json.path("id").asLong() }).containsExactlyInAnyOrder(501L, 502L)
    }

    private fun register(user: TestUser, withId: Boolean) = if (withId) api.register(user) else api.registerWithoutId(user)

    private fun registerAtTheSameTime(first: TestUser, second: TestUser, withId: Boolean = true): List<PaymentPlanApiClient.Reply> {
        val barrier = CyclicBarrier(2)
        val executor = Executors.newFixedThreadPool(2)
        return try {
            listOf(first, second)
                .map { user -> executor.submit<PaymentPlanApiClient.Reply> { barrier.await(); register(user, withId) } }
                .map { it.get() }
        } finally {
            executor.shutdown()
        }
    }
}
