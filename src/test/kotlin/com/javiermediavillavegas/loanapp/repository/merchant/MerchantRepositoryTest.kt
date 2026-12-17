package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.domain.services.outports.FindMerchant
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveMerchant
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** Database test of [MerchantRepository] and the `merchant` table: saving and finding. */
@DatabaseTest
class MerchantRepositoryTest {

    @Autowired
    private lateinit var repository: MerchantRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private val createdAt = Instant.parse("2026-12-17T10:15:30Z")

    private fun save(name: String, date: Instant = createdAt): Merchant =
        repository.save(SaveMerchant.Input(MerchantValues(name), date)).merchant

    private fun find(id: Long): Merchant? {
        entityManager.clear()
        return repository.find(FindMerchant.Input(id)).merchant
    }

    @Test
    fun answersTheMerchantAsItWasStoredWithItsId() {
        val saved = save("Book Store", Instant.parse("2026-12-17T10:15:30.999Z"))

        assertThat(saved).isEqualTo(Merchant(saved.id, "Book Store", createdAt))
        assertThat(find(saved.id)).isEqualTo(saved)
    }

    @Test
    fun storesTheCreationDateInUtc() {
        val saved = save("Book Store")

        val stored = jdbc.queryForObject(
            "SELECT DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') FROM merchant WHERE id = ?",
            String::class.java,
            saved.id,
        )

        assertThat(stored).isEqualTo("2026-12-17 10:15:30")
    }

    @Test
    fun givesTwoMerchantsWithTheSameNameTheirOwnIds() {
        val first = save("Book Store")
        val second = save("Book Store")

        assertThat(second.id).isNotEqualTo(first.id)
    }

    @Test
    fun findsNothingWhenThereAreNoMerchants() {
        assertThat(find(5)).isNull()
    }

    @Test
    fun findsNothingWhenOnlyOtherMerchantsExist() {
        val other = save("Book Store")

        assertThat(find(other.id + 1)).isNull()
    }

    @Test
    fun findsTheMerchantAmongOthers() {
        save("Book Store")
        val wanted = save("Bike Store")
        save("Toy Store")

        assertThat(find(wanted.id)).isEqualTo(wanted)
    }
}
