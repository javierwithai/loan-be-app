package com.javiermediavillavegas.loanapp.repository.idempotencykey

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.exception.OperationAlreadyPerformedException
import com.javiermediavillavegas.loanapp.domain.services.outports.FindIdempotencyKey
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of [IdempotencyKeyRepository] and the `idempotency_key` table: saving and finding. */
@DatabaseTest
class IdempotencyKeyRepositoryTest {

    @Autowired
    private lateinit var repository: IdempotencyKeyRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private fun save(key: String) = repository.save(SaveIdempotencyKey.Input(key))

    private fun isStored(key: String): Boolean {
        entityManager.clear()
        return repository.find(FindIdempotencyKey.Input(key)).found
    }

    @Test
    fun findsNoKeyWhenThereAreNone() {
        assertThat(isStored("order-1")).isFalse()
    }

    @Test
    fun findsNoKeyWhenOnlyOtherKeysAreStored() {
        save("order-2")
        save("order-3")

        assertThat(isStored("order-1")).isFalse()
    }

    @Test
    fun findsAKeyAmongOthers() {
        save("order-1")
        save("order-2")

        assertThat(isStored("order-1")).isTrue()
    }

    @Test
    fun storesTheKeyAsItWasSent() {
        save("order-1")

        assertThat(jdbc.queryForList("SELECT key_value FROM idempotency_key", String::class.java))
            .containsExactly("order-1")
    }

    @Test
    fun saysThatAKeyIsAlreadyUsed() {
        save("order-1")

        assertThatThrownBy { save("order-1") }.isInstanceOf(OperationAlreadyPerformedException::class.java)
    }

    @Test
    fun saysThatAKeyIsAlreadyUsedWhenOtherKeysAreStoredToo() {
        save("order-1")
        save("order-2")

        assertThatThrownBy { save("order-2") }.isInstanceOf(OperationAlreadyPerformedException::class.java)
    }

    @Test
    fun aKeyThatDiffersOnlyInCapitalsIsAnotherKey() {
        save("order-1")

        save("ORDER-1")

        assertThat(isStored("ORDER-1")).isTrue()
        assertThat(isStored("Order-1")).isFalse()
    }

    @Test
    fun aKeyThatDiffersOnlyInAccentsIsAnotherKey() {
        save("order-é")

        save("order-e")

        assertThat(isStored("order-e")).isTrue()
    }

    @Test
    fun aKeyThatDiffersOnlyInATrailingSpaceIsAnotherKey() {
        save("order-1")

        save("order-1 ")

        assertThat(isStored("order-1 ")).isTrue()
    }

    @Test
    fun storesAKeyOf64Characters() {
        save("a".repeat(64))

        assertThat(isStored("a".repeat(64))).isTrue()
    }

    @Test
    fun storesAKeyOf64Emojis() {
        save("😀".repeat(64))

        assertThat(isStored("😀".repeat(64))).isTrue()
    }

    @Test
    fun doesNotTakeAKeyThatIsTooLongForADuplicate() {
        assertThatThrownBy { save("a".repeat(65)) }.isInstanceOf(DataIntegrityViolationException::class.java)
    }
}
