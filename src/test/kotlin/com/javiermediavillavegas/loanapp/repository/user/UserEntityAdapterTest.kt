package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.repository.user.adapter.UserEntityAdapter
import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [UserEntityAdapter]: both directions. */
class UserEntityAdapterTest {

    private val adapter = UserEntityAdapter()
    private val createdAt = Instant.parse("2026-12-17T10:15:30Z")
    private val ana = User(20, "Ana", "García", 30, "Ana@Example.com", 150_000, createdAt)
    private val newAna = NewUser(20, "Ana", "García", 30, "Ana@Example.com", 150_000, createdAt)

    @Test
    fun turnsAnEntityIntoAUser() {
        val entity = UserEntity().apply {
            userId = 20
            firstName = "Ana"
            lastName = "García"
            age = 30
            email = "Ana@Example.com"
            creditLimit = 150_000
            createdAt = this@UserEntityAdapterTest.createdAt
        }

        val user = adapter.toModel(entity)

        assertThat(user).isEqualTo(ana)
    }

    @Test
    fun turnsAUserIntoAnEntityKeepingTheEmailAsTyped() {
        val entity = adapter.toEntity(newAna, 20)

        assertThat(entity.id).isEqualTo(20)
        assertThat(entity.firstName).isEqualTo("Ana")
        assertThat(entity.lastName).isEqualTo("García")
        assertThat(entity.age).isEqualTo(30)
        assertThat(entity.email).isEqualTo("Ana@Example.com")
        assertThat(entity.creditLimit).isEqualTo(150_000)
        assertThat(entity.createdAt).isEqualTo(createdAt)
    }

    @Test
    fun cutsTheDateToWholeSecondsWithoutRoundingUp() {
        val user = newAna.copy(createdAt = Instant.parse("2026-12-17T10:15:30.999Z"))

        val entity = adapter.toEntity(user, 20)

        assertThat(entity.createdAt).isEqualTo(createdAt)
    }

    @Test
    fun turnsANewUserAndTheIdTheDatabaseAssignedIntoAUser() {
        val user = adapter.toModel(newAna.copy(id = null), 501)

        assertThat(user).isEqualTo(ana.copy(id = 501))
    }

    @Test
    fun cutsTheDateOfANewUserToWholeSeconds() {
        val user = adapter.truncated(newAna.copy(createdAt = Instant.parse("2026-12-17T10:15:30.999Z")))

        assertThat(user.createdAt).isEqualTo(createdAt)
    }
}
