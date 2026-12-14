package com.javiermediavillavegas.loanapp.repository.smoke

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.repository.smoke.entity.SmokeEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.RepeatedTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.transaction.TestTransaction

/**
 * Proves database tests do not interfere with each other (TESTING.md, TEST DESIGN): each test runs in a transaction
 * that is rolled back, so what one test writes is gone before the next one starts.
 *
 * The same test runs twice, each repetition in its own transaction. Both start by checking the table is empty and
 * then insert a row. Whichever runs second would find the first one's row if it had not been rolled back, so the check
 * does not depend on the order the repetitions run in.
 */
@DatabaseTest
class SmokeRollbackTest {

    @Autowired
    private lateinit var repository: SmokeRepository

    @RepeatedTest(2)
    fun eachTestStartsWithoutTheRowsOfPreviousTests() {
        assertThat(TestTransaction.isActive()).isTrue()
        assertThat(TestTransaction.isFlaggedForRollback()).isTrue()
        assertThat(repository.count()).isZero()

        repository.saveAndFlush(SmokeEntity("written by this test only"))

        assertThat(repository.count()).isEqualTo(1)
    }
}
