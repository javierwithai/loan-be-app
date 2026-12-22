package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.DomainViolation
import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.Subject
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.ValidationFailedException
import com.javiermediavillavegas.loanapp.domain.exception.ViolationRule
import com.javiermediavillavegas.loanapp.domain.model.DefaultCreditLimit
import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.model.UserValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import com.javiermediavillavegas.loanapp.domain.validators.UserValidator
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

/** Unit test (no Spring) of [RegisterUserService], with its dependencies mocked. */
@Isolated
class RegisterUserServiceTest {

    private val now = Instant.parse("2026-12-17T10:15:30Z")
    private val values = UserValues("Ana", "García", 30, "ana@example.com")
    private val ana = User(20, "Ana", "García", 30, "ana@example.com", 200_000, now)
    private val newAna = NewUser(20, "Ana", "García", 30, "ana@example.com", 200_000, now)

    private val saveUser = mock<SaveUser>()
    private val userValidator = mock<UserValidator>()
    private val service = RegisterUserService(
        saveUser,
        userValidator,
        DefaultCreditLimit(200_000),
        Clock.fixed(now, ZoneOffset.UTC),
    )
    private val log = LogCapture(RegisterUserService::class.java)

    private val input = RegisterUser.Input(userId = 20, values = values)

    @BeforeEach
    fun savingWorks() {
        whenever(saveUser.save(SaveUser.Input(newAna))).thenReturn(SaveUser.Output(ana))
    }

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    @Test
    fun validatesThenSaves() {
        service.register(input)

        inOrder(userValidator, saveUser) {
            verify(userValidator).validate(values)
            verify(saveUser).save(SaveUser.Input(newAna))
        }
    }

    @Test
    fun answersTheSavedUserWithTheDefaultCreditLimitAndTheDateOfTheClock() {
        val output = service.register(input)

        assertThat(output.user).isEqualTo(ana)
    }

    @Test
    fun doesNotSaveAUserWhoseValuesAreNotValid() {
        val violations = listOf(DomainViolation("age", ViolationRule.AT_LEAST, mapOf("min" to 18)))
        whenever(userValidator.validate(values)).doThrow(ValidationFailedException(Subject.USER, violations))

        assertThatThrownBy { service.register(input) }.isInstanceOf(ValidationFailedException::class.java)

        verifyNoInteractions(saveUser)
    }

    @Test
    fun letsATakenEmailFailTheRegistration() {
        whenever(saveUser.save(any())).doThrow(EmailAlreadyRegisteredException())

        assertThatThrownBy { service.register(input) }.isInstanceOf(EmailAlreadyRegisteredException::class.java)

        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun letsAnIdThatIsAlreadyRegisteredFailTheRegistration() {
        whenever(saveUser.save(any())).doThrow(UserAlreadyRegisteredException(20))

        assertThatThrownBy { service.register(input) }.isInstanceOf(UserAlreadyRegisteredException::class.java)

        assertThat(log.lines()).isEmpty()
    }

    @Test
    fun savesAUserWithoutAnIdWhenNoneIsGiven() {
        val newBea = NewUser(null, "Ana", "García", 30, "ana@example.com", 200_000, now)
        val bea = ana.copy(id = 501)
        whenever(saveUser.save(SaveUser.Input(newBea))).thenReturn(SaveUser.Output(bea))

        val output = service.register(RegisterUser.Input(userId = null, values = values))

        assertThat(output.user).isEqualTo(bea)
    }

    @Test
    fun logsTheIdTheRepositoryAssignedWhenNoneWasGiven() {
        val newBea = NewUser(null, "Ana", "García", 30, "ana@example.com", 200_000, now)
        whenever(saveUser.save(SaveUser.Input(newBea))).thenReturn(SaveUser.Output(ana.copy(id = 501)))

        service.register(RegisterUser.Input(userId = null, values = values))

        assertThat(log.lines()).containsExactly("INFO User 501 registered")
    }

    @Test
    fun logsTheRegistrationWithTheIdAndNoPersonalData() {
        service.register(input)

        assertThat(log.lines()).containsExactly("INFO User 20 registered")
    }
}
