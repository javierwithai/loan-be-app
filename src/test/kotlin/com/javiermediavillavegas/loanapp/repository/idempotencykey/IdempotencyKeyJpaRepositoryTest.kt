package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.repository.idempotencykey.entity.IdempotencyKeyEntity
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException

/** Database test of the `idempotency_key` table through [IdempotencyKeyJpaRepository]: the mapping and that saving only inserts. */
@DatabaseTest
class IdempotencyKeyJpaRepositoryTest {

    @Autowired
    private lateinit var repository: IdempotencyKeyJpaRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private fun save(key: String) {
        repository.saveAndFlush(IdempotencyKeyEntity(key))
        entityManager.clear()
    }

    @Test
    fun savesAKeyAndReadsItBack() {
        save("order-1")

        val found = repository.findById("order-1").orElseThrow()

        assertThat(found.keyValue).isEqualTo("order-1")
        assertThat(found.id).isEqualTo("order-1")
        assertThat(found.isNew).isFalse()
    }

    @Test
    fun aKeyThatWasNotStoredIsNew() {
        assertThat(IdempotencyKeyEntity("order-1").isNew).isTrue()
    }

    @Test
    fun neverGoesOnWithAKeyThatIsAlreadyStored() {
        save("order-1")

        assertThatThrownBy { save("order-1") }.isInstanceOf(DataIntegrityViolationException::class.java)
    }
}
