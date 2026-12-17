package com.javiermediavillavegas.loanapp.domain.model

import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test of [User]. */
class UserTest {

    @Test
    fun keepsWhatItWasCreatedWith() {
        val createdAt = Instant.parse("2026-12-16T10:15:30Z")

        val user = User(20, "Ana", "García", 30, "ana@example.com", 150_000, createdAt)

        assertThat(user.id).isEqualTo(20)
        assertThat(user.firstName).isEqualTo("Ana")
        assertThat(user.lastName).isEqualTo("García")
        assertThat(user.age).isEqualTo(30)
        assertThat(user.email).isEqualTo("ana@example.com")
        assertThat(user.creditLimit).isEqualTo(150_000)
        assertThat(user.createdAt).isEqualTo(createdAt)
    }
}
