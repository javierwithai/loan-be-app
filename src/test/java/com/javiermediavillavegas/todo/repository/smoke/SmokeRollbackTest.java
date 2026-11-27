package com.javiermediavillavegas.todo.repository.smoke;

import com.javiermediavillavegas.todo.TestcontainersConfiguration;
import com.javiermediavillavegas.todo.repository.smoke.entity.SmokeEntity;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves database tests do not interfere with each other (ARCHITECTURE.md, TESTS): each test runs in a transaction
 * that is rolled back, so what one test writes is gone before the next one starts.
 *
 * <p>The same test runs twice, each repetition in its own transaction. Both start by checking the table is empty and
 * then insert a row. Whichever runs second would find the first one's row if it had not been rolled back, so the check
 * does not depend on the order the repetitions run in.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SmokeRollbackTest {

    @Autowired
    private SmokeRepository repository;

    @RepeatedTest(2)
    void eachTestStartsWithoutTheRowsOfPreviousTests() {
        assertThat(TestTransaction.isActive()).isTrue();
        assertThat(TestTransaction.isFlaggedForRollback()).isTrue();
        assertThat(repository.count()).isZero();

        repository.saveAndFlush(new SmokeEntity("written by this test only"));

        assertThat(repository.count()).isEqualTo(1);
    }
}
