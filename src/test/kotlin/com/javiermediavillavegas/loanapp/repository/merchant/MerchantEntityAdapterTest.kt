package com.javiermediavillavegas.loanapp.repository.merchant

import com.javiermediavillavegas.loanapp.domain.model.Merchant
import com.javiermediavillavegas.loanapp.domain.model.MerchantValues
import com.javiermediavillavegas.loanapp.repository.merchant.adapter.MerchantEntityAdapter
import com.javiermediavillavegas.loanapp.repository.merchant.entity.MerchantEntity
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Unit test (no Spring) of [MerchantEntityAdapter]: both directions. */
class MerchantEntityAdapterTest {

    private val adapter = MerchantEntityAdapter()
    private val createdAt = Instant.parse("2026-12-17T10:15:30Z")

    private fun entity(id: Long?) = MerchantEntity().apply {
        this.id = id
        name = "Book Store"
        createdAt = this@MerchantEntityAdapterTest.createdAt
    }

    @Test
    fun turnsAnEntityIntoAMerchant() {
        val merchant = adapter.toModel(entity(5))

        assertThat(merchant).isEqualTo(Merchant(5, "Book Store", createdAt))
    }

    @Test
    fun refusesAnEntityThatWasNeverSaved() {
        assertThatThrownBy { adapter.toModel(entity(null)) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessage("The merchant has no id: it was never saved")
    }

    @Test
    fun turnsTheValuesOfANewMerchantIntoAnEntityWithoutId() {
        val entity = adapter.toNewEntity(MerchantValues("Book Store"), createdAt)

        assertThat(entity.id).isNull()
        assertThat(entity.name).isEqualTo("Book Store")
        assertThat(entity.createdAt).isEqualTo(createdAt)
    }

    @Test
    fun cutsTheDateToWholeSecondsWithoutRoundingUp() {
        val entity = adapter.toNewEntity(MerchantValues("Book Store"), Instant.parse("2026-12-17T10:15:30.999Z"))

        assertThat(entity.createdAt).isEqualTo(createdAt)
    }
}
