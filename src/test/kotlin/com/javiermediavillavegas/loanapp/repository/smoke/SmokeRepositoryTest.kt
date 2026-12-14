package com.javiermediavillavegas.loanapp.repository.smoke

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.repository.smoke.entity.SmokeEntity
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

/**
 * Database smoke test: proves JPA, Flyway and the TestContainers MySQL work together by saving an entity and reading
 * it back from the real database.
 *
 * [DatabaseTest]: shared context and container, and every test's changes are rolled back.
 */
@DatabaseTest
class SmokeRepositoryTest {

    @Autowired
    private lateinit var repository: SmokeRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    @Test
    fun savesAnEntityAndReadsItBack() {
        val saved = repository.saveAndFlush(SmokeEntity("smoke"))
        // Without clearing, findById would return the cached instance and never reach MySQL.
        entityManager.clear()

        val found = repository.findById(saved.id!!).orElseThrow()

        assertThat(saved.id).isNotNull()
        assertThat(found).isNotSameAs(saved)
        assertThat(found.id).isEqualTo(saved.id)
        assertThat(found.name).isEqualTo("smoke")
    }
}
