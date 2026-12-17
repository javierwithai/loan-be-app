package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.controller.adapter.MerchantAdapter
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import com.javiermediavillavegas.loanapp.domain.exception.MerchantNotFoundException
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.services.inports.GetMerchant
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.assertj.MockMvcTester

/** Slice test (web layer only) of `GET /v1/merchants/{merchantId}`, with the use case mocked. */
@WebMvcTest(GetMerchantController::class)
@Import(MerchantAdapter::class)
@Execution(ExecutionMode.SAME_THREAD)
class GetMerchantControllerTest {

    @Autowired
    private lateinit var mvc: MockMvcTester

    @MockitoBean
    private lateinit var getMerchant: GetMerchant

    private val bookStore = Merchant(5, "Book Store", Instant.parse("2026-12-17T10:15:30Z"))

    private fun get(uri: String, userId: String?) =
        mvc.get().uri(uri).contextPath("/loan-app").let { request ->
            if (userId != null) request.header("Requesting-User-Id", userId) else request
        }

    @Test
    fun answersTheMerchantToAnOperator() {
        whenever(getMerchant.get(GetMerchant.Input(1, 5))).thenReturn(GetMerchant.Output(bookStore))

        val result = mvc.perform(get("/loan-app/v1/merchants/5", "1"))

        assertThat(result).hasStatus(200)
        assertThat(result).bodyJson().isStrictlyEqualTo(
            """
            { "id": 5, "name": "Book Store", "createdAt": "2026-12-17T10:15:30Z" }
            """.trimIndent()
        )
        verify(getMerchant).get(GetMerchant.Input(1, 5))
    }

    @Test
    fun answers403WhenTheRequestingUserIsNotAnOperator() {
        whenever(getMerchant.get(GetMerchant.Input(20, 5))).doThrow(ForbiddenException())

        assertThat(get("/loan-app/v1/merchants/5", "20")).hasStatus(403).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Forbidden", "status": 403, "detail": "You do not have permission to do this.", "code": "FORBIDDEN" }
                """.trimIndent()
            )
    }

    @Test
    fun answers404WhenNoMerchantHasThatId() {
        whenever(getMerchant.get(GetMerchant.Input(1, 99))).doThrow(MerchantNotFoundException(99))

        assertThat(get("/loan-app/v1/merchants/99", "1")).hasStatus(404).hasContentType(MediaType.APPLICATION_PROBLEM_JSON).bodyJson()
            .isStrictlyEqualTo(
                """
                { "title": "Not Found", "status": 404, "detail": "We could not find that merchant.", "code": "MERCHANT_NOT_FOUND" }
                """.trimIndent()
            )
    }

    @Test
    fun reportsAMissingUserHeaderAndAsksNothing() {
        assertThat(get("/loan-app/v1/merchants/5", null)).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "REQUIRED", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(getMerchant)
    }

    @Test
    fun reportsAUserHeaderThatIsNotANumberAndAsksNothing() {
        assertThat(get("/loan-app/v1/merchants/5", "abc")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "Requesting-User-Id", "code" to "NOT_A_NUMBER", "message" to "We could not tell who you are. Please sign in again."))
        )
        verifyNoInteractions(getMerchant)
    }

    @Test
    fun reportsAnIdThatIsNotANumberAndAsksNothing() {
        assertThat(get("/loan-app/v1/merchants/abc", "1")).hasStatus(400).bodyJson().extractingPath("\$.errors").isEqualTo(
            listOf(mapOf("field" to "merchantId", "code" to "NOT_A_NUMBER", "message" to "The merchant must be a number."))
        )
        verifyNoInteractions(getMerchant)
    }
}
