package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Database test of the `user` table through [UserJpaRepository]: the mapping, that saving only inserts, the unique email
 * and the CHECK constraints (written directly, as the domain would never let them through).
 */
@DatabaseTest
class UserJpaRepositoryTest {

    @Autowired
    private lateinit var repository: UserJpaRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private fun entity(id: Long = 20, email: String = "ana@example.com") = UserEntity().apply {
        userId = id
        firstName = "Ana"
        lastName = "García"
        age = 30
        this.email = email
        creditLimit = 150_000
        createdAt = Instant.parse("2026-12-17T10:15:30Z")
    }

    private fun insertDirectly(age: Int = 30, creditLimit: Long = 150_000) = jdbc.update(
        "INSERT INTO user (id, first_name, last_name, age, email, credit_limit, created_at) " +
            "VALUES (20, 'Ana', 'García', ?, 'ana@example.com', ?, '2026-12-17 10:15:30')",
        age, creditLimit,
    )

    private fun save(entity: UserEntity) {
        repository.saveAndFlush(entity)
        entityManager.clear()
    }

    @Test
    fun savesAUserAndReadsItBackWithEveryValue() {
        save(entity())

        val found = repository.findById(20).orElseThrow()

        assertThat(found).usingRecursiveComparison().ignoringFields("newEntity").isEqualTo(entity())
        assertThat(found.isNew).isFalse()
    }

    @Test
    fun storesTheCreationDateInUtc() {
        save(entity())

        val stored = jdbc.queryForObject(
            "SELECT DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') FROM user WHERE id = 20",
            String::class.java,
        )

        assertThat(stored).isEqualTo("2026-12-17 10:15:30")
    }

    @Test
    fun neverOverwritesTheUserThatHasTheSameId() {
        save(entity(email = "ana@example.com"))

        assertThatThrownBy { save(entity(email = "other@example.com")) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun rejectsASecondUserWithTheSameEmailInOtherCapitals() {
        save(entity(id = 20, email = "ana@example.com"))

        assertThatThrownBy { save(entity(id = 30, email = "ANA@Example.com")) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }

    @Test
    fun emailsThatDifferInAnAccentAreDifferent() {
        save(entity(id = 20, email = "jose@example.com"))

        assertThatCode { save(entity(id = 30, email = "josé@example.com")) }.doesNotThrowAnyException()
    }

    @Test
    fun acceptsARowThatKeepsEveryConstraint() {
        assertThatCode { insertDirectly(age = 18, creditLimit = 0) }.doesNotThrowAnyException()
    }

    @Test
    fun rejectsAnAgeUnder18() {
        assertThatThrownBy { insertDirectly(age = 17) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_user_age")
    }

    @Test
    fun rejectsAnAgeOver120() {
        assertThatThrownBy { insertDirectly(age = 121) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_user_age")
    }

    @Test
    fun rejectsANegativeCreditLimit() {
        assertThatThrownBy { insertDirectly(creditLimit = -1) }
            .isInstanceOf(DataAccessException::class.java)
            .hasMessageContaining("ck_user_credit_limit")
    }
}
