package com.javiermediavillavegas.todo.repository.smoke;

import com.javiermediavillavegas.todo.TestcontainersConfiguration;
import com.javiermediavillavegas.todo.repository.smoke.entity.SmokeEntity;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Database smoke test: proves JPA, Flyway and the TestContainers MySQL work together by saving an entity and reading
 * it back from the real database.
 *
 * <p>Same setup as the other database tests ({@link SpringBootTest} + {@link TestcontainersConfiguration}), so it
 * reuses the cached context and the shared container. {@link Transactional} rolls back every test's changes.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SmokeRepositoryTest {

    @Autowired
    private SmokeRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAnEntityAndReadsItBack() {
        SmokeEntity saved = repository.saveAndFlush(new SmokeEntity("smoke"));
        // Without clearing, findById would return the cached instance and never reach MySQL.
        entityManager.clear();

        SmokeEntity found = repository.findById(saved.getId()).orElseThrow();

        assertThat(saved.getId()).isNotNull();
        assertThat(found).isNotSameAs(saved);
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getName()).isEqualTo("smoke");
    }
}
