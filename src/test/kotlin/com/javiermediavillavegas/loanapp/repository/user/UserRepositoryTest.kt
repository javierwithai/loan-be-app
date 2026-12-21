package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.DatabaseTest
import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import jakarta.persistence.EntityManager
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension

/** Database test of [UserRepository]: saving, finding and what it says when the database refuses a user. */
@DatabaseTest
@ExtendWith(OutputCaptureExtension::class)
class UserRepositoryTest {

    @Autowired
    private lateinit var repository: UserRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private val createdAt = Instant.parse("2026-12-17T10:15:30Z")

    private fun user(id: Long = 20, email: String = "ana@example.com") =
        User(id, "Ana", "García", 30, email, 150_000, createdAt)

    /** Each save is a request of its own: nothing of the earlier ones stays in memory. */
    private fun save(user: User): User {
        entityManager.clear()
        val newUser = with(user) { NewUser(id, firstName, lastName, age, email, creditLimit, createdAt) }
        return repository.save(SaveUser.Input(newUser)).user
    }

    private fun find(id: Long): User? {
        entityManager.clear()
        return repository.find(FindUser.Input(id)).user
    }

    @Test
    fun answersTheUserAsItWasStored() {
        val saved = save(user().copy(createdAt = Instant.parse("2026-12-17T10:15:30.999Z")))

        assertThat(saved).isEqualTo(user())
        assertThat(find(20)).isEqualTo(user())
    }

    @Test
    fun findsNobodyWhenThereAreNoUsers() {
        assertThat(find(20)).isNull()
    }

    @Test
    fun findsNobodyWhenOnlyOtherUsersExist() {
        save(user(30, "bea@example.com"))

        assertThat(find(20)).isNull()
    }

    @Test
    fun findsTheUserAmongOthers() {
        save(user(20, "ana@example.com"))
        save(user(30, "bea@example.com"))
        save(user(40, "eva@example.com"))

        assertThat(find(30)).isEqualTo(user(30, "bea@example.com"))
    }

    @Test
    fun saysThatAnIdIsAlreadyRegistered() {
        save(user(20, "ana@example.com"))

        assertThatThrownBy { save(user(20, "other@example.com")) }
            .isInstanceOf(UserAlreadyRegisteredException::class.java)
            .hasMessage("User 20 is already registered.")
    }

    @Test
    fun saysThatAnEmailIsTakenWhateverItsCapitals() {
        save(user(20, "ana@example.com"))

        assertThatThrownBy { save(user(30, "ANA@Example.com")) }
            .isInstanceOf(EmailAlreadyRegisteredException::class.java)
    }

    @Test
    fun saysThatTheIdIsRegisteredWhenTheEmailIsTakenToo() {
        save(user())

        assertThatThrownBy { save(user()) }.isInstanceOf(UserAlreadyRegisteredException::class.java)
    }

    @Test
    fun writesNoEmailInTheLogsWhenItRefusesADuplicate(output: CapturedOutput) {
        save(user(20, "secret.duplicate@example.com"))

        assertThatThrownBy { save(user(30, "secret.duplicate@example.com")) }
            .isInstanceOf(EmailAlreadyRegisteredException::class.java)

        assertThat(output.all).doesNotContain("secret.duplicate")
    }
}
