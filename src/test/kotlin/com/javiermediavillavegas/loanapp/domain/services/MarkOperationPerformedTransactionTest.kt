package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.services.inports.MarkOperationPerformed
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveIdempotencyKey
import javax.sql.DataSource
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.transaction.IllegalTransactionStateException
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.EnableTransactionManagement
import org.springframework.transaction.support.TransactionTemplate

/**
 * Proves that [MarkOperationPerformedService] only works inside the transaction of the operation it marks: a key
 * stored alone would stay even if the operation failed. A minimal context, with a transaction manager and no database.
 */
class MarkOperationPerformedTransactionTest {

    private val saveIdempotencyKey = mock<SaveIdempotencyKey>()

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    class TransactionsConfiguration(private val saveIdempotencyKey: SaveIdempotencyKey) {

        @Bean
        fun transactionManager(): PlatformTransactionManager = DataSourceTransactionManager(
            mock<DataSource>().also { whenever(it.connection).thenReturn(mock()) },
        )

        @Bean
        fun markOperationPerformed(): MarkOperationPerformed = MarkOperationPerformedService(saveIdempotencyKey)
    }

    private val contextRunner = ApplicationContextRunner()
        .withBean(SaveIdempotencyKey::class.java, { saveIdempotencyKey })
        .withUserConfiguration(TransactionsConfiguration::class.java)

    @Test
    fun isRefusedWhenNoTransactionIsRunning() {
        contextRunner.run { context ->
            val service = context.getBean(MarkOperationPerformed::class.java)

            val failure = runCatching { service.mark(MarkOperationPerformed.Input("order-1")) }.exceptionOrNull()

            assertThat(failure).isInstanceOf(IllegalTransactionStateException::class.java)
            verifyNoInteractions(saveIdempotencyKey)
        }
    }

    @Test
    fun joinsTheTransactionOfTheOperationThatCallsIt() {
        contextRunner.run { context ->
            val service = context.getBean(MarkOperationPerformed::class.java)
            val transaction = TransactionTemplate(context.getBean(PlatformTransactionManager::class.java))

            transaction.executeWithoutResult { service.mark(MarkOperationPerformed.Input("order-1")) }

            verify(saveIdempotencyKey).save(SaveIdempotencyKey.Input("order-1"))
        }
    }
}
