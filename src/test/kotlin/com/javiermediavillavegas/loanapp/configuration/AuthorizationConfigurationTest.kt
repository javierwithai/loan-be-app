package com.javiermediavillavegas.loanapp.configuration

import com.javiermediavillavegas.loanapp.domain.authorization.OperatorAuthorization
import com.javiermediavillavegas.loanapp.domain.exception.ForbiddenException
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer
import org.springframework.boot.test.context.runner.ApplicationContextRunner

/** Proves the operators come from `app.authorization.operator-ids`. A minimal context, so it needs no database. */
class AuthorizationConfigurationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(PropertiesConfiguration::class.java, AuthorizationConfiguration::class.java)

    @Test
    fun theIdsOfThePropertyAreTheOperators() {
        contextRunner
            .withPropertyValues("app.authorization.operator-ids=1,2")
            .run { context ->
                val authorization = context.getBean(OperatorAuthorization::class.java)

                assertThatCode { authorization.requireOperator(1) }.doesNotThrowAnyException()
                assertThatCode { authorization.requireOperator(2) }.doesNotThrowAnyException()
                assertThatThrownBy { authorization.requireOperator(3) }.isInstanceOf(ForbiddenException::class.java)
            }
    }

    @Test
    fun withoutThePropertyNobodyIsAnOperator() {
        contextRunner.run { context ->
            val authorization = context.getBean(OperatorAuthorization::class.java)

            assertThatThrownBy { authorization.requireOperator(1) }.isInstanceOf(ForbiddenException::class.java)
        }
    }

    @Test
    fun theLocalProfileHasOperatorOne() {
        contextRunner
            .withInitializer(ConfigDataApplicationContextInitializer())
            .withPropertyValues("spring.profiles.active=local")
            .run { context ->
                val authorization = context.getBean(OperatorAuthorization::class.java)

                assertThatCode { authorization.requireOperator(1) }.doesNotThrowAnyException()
                assertThatThrownBy { authorization.requireOperator(2) }.isInstanceOf(ForbiddenException::class.java)
            }
    }
}
