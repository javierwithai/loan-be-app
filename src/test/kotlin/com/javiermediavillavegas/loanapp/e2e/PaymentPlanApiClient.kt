package com.javiermediavillavegas.loanapp.e2e

import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
 * What an end-to-end test needs to talk to the running application about payment plans: real HTTP, and an answer that
 * is never turned into an exception, so the tests can check error statuses and bodies too.
 */
class PaymentPlanApiClient(port: Int, private val contextPath: String) {

    private val client = RestClient.create("http://localhost:$port")
    private val mapper = JsonMapper.builder().build()

    /** What the application answered. */
    inner class Reply(val status: Int, val location: String?, val body: String) {
        val json: JsonNode by lazy { mapper.readTree(body) }

        /** The `field`s of the `errors` list of a validation failure, in order. */
        fun errorFields(): List<String> = json.path("errors").asSequence().map { it.path("field").asString() }.toList()

        /** The `code` of every entry of the `errors` list, in order. */
        fun errorCodes(): List<String> = json.path("errors").asSequence().map { it.path("code").asString() }.toList()

        /** The `code` of a Problem Details answer. */
        fun problemCode(): String = json.path("code").asString()

        /** The `code` of every plan of a list answer, in order. */
        fun planCodes(): List<String> = json.asSequence().map { it.path("code").asString() }.toList()
    }

    fun send(
        method: HttpMethod,
        path: String,
        body: String? = null,
        userId: String? = null,
        idempotencyKey: String? = null,
    ): Reply =
        client.method(method)
            .uri("$contextPath$path")
            .contentType(MediaType.APPLICATION_JSON)
            .headers { headers -> if (userId != null) headers.set("Requesting-User-Id", userId) }
            .headers { headers -> if (idempotencyKey != null) headers.set("Idempotency-Key", idempotencyKey) }
            .apply { if (body != null) body(body) }
            .exchange { _, response ->
                Reply(response.statusCode.value(), response.headers.location?.toString(), response.bodyTo(String::class.java).orEmpty())
            }

    /** Creates a plan as the given operator (1 by default, the one the local profile lists). */
    fun create(body: String, userId: String? = "1") = send(HttpMethod.POST, "/v1/payment-plans", body, userId)

    /** Reads whatever a `Location` header or a path points to. */
    fun get(path: String, userId: String? = null) = send(HttpMethod.GET, path, userId = userId)

    fun list(query: String = "", userId: String? = null) = get("/v1/payment-plans$query", userId)

    fun retire(planId: Long, userId: String? = "1", body: String = """{ "status": "RETIRED" }""") =
        send(HttpMethod.PATCH, "/v1/payment-plans/$planId", body, userId)

    companion object {
        /** The JSON to create a plan; the defaults are the `PAY_IN_4` plan of the spec. */
        fun planJson(
            code: String = "PAY_IN_4",
            name: String = "Pay in 4",
            installments: Int = 4,
            frequency: String = "BIWEEKLY",
            aprBasisPoints: Int = 0,
            minAmount: Long = 5000,
            maxAmount: Long = 100000,
        ) = """
            { "code": "$code", "name": "$name", "installments": $installments, "frequency": "$frequency",
              "aprBasisPoints": $aprBasisPoints, "minAmount": $minAmount, "maxAmount": $maxAmount }
        """.trimIndent()
    }
}
