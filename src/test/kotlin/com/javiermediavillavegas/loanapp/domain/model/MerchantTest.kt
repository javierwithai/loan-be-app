package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [Merchant]. */
class MerchantTest {

    @Test
    fun keepsWhatItWasCreatedWith() {
        val createdAt = Instant.parse("2026-12-16T10:15:30Z")

        val merchant = Merchant(1, "Book Store", createdAt)

        assertThat(merchant.id).isEqualTo(1)
        assertThat(merchant.name).isEqualTo("Book Store")
        assertThat(merchant.createdAt).isEqualTo(createdAt)
    }
}
