package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUsers
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

/** Database test of [UserRepository]: finding every user, newest first. */
@DatabaseTest
class UserRepositoryFindAllTest {

    @Autowired
    private lateinit var repository: UserRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 150_000, Instant.parse("2026-12-16T10:15:30Z"))
    private val luis = User(30, "Luis", "Pérez", 18, "luis@example.com", 150_000, Instant.parse("2026-12-18T10:15:30Z"))
    private val marta =
        User(40, "Marta", "López", 120, "marta@example.com", 150_000, Instant.parse("2026-12-10T10:15:30Z"))

    /** Each save is a request of its own: nothing of the earlier ones stays in memory. */
    private fun save(user: User) {
        repository.save(SaveUser.Input(user))
        entityManager.clear()
    }

    private fun findAll(): List<User> = repository.findAll(FindUsers.Input).users

    @Test
    fun findsNobodyWhenThereAreNoUsers() {
        assertThat(findAll()).isEmpty()
    }

    @Test
    fun findsTheOnlyUserAsItWasStored() {
        save(ana)

        assertThat(findAll()).containsExactly(ana)
    }

    @Test
    fun findsTheNewestRegistrationFirstWhateverTheIds() {
        save(ana)
        save(luis)
        save(marta)

        assertThat(findAll()).containsExactly(luis, ana, marta)
    }

    @Test
    fun findsTheGreaterIdFirstWhenTwoWereRegisteredAtTheSameInstant() {
        val bea = ana.copy(id = 50, email = "bea@example.com")
        save(bea)
        save(ana)

        assertThat(findAll()).containsExactly(bea, ana)
    }
}
