package com.javiermediavillavegas.loanapp.controller

import com.javiermediavillavegas.loanapp.LogCapture
import com.javiermediavillavegas.loanapp.domain.exception.DomainException
import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserNotFoundException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import org.springframework.mock.web.MockHttpServletRequest

/** Unit test (no Spring) of the line [ApiExceptionHandler] writes for each refusal about a user. */
@Isolated
class UserRefusalLogTest {

    private val handler = ApiExceptionHandler()
    private val log = LogCapture(ApiExceptionHandler::class.java)
    private val request = MockHttpServletRequest("POST", "/loan-app/v1/users")

    @AfterEach
    fun stopCapturing() {
        log.close()
    }

    // TODO(2026-12-16, Javier) LOAN_APP-7: the handler answers these in Controller (task 12); then nothing is caught.
    private fun lineFor(exception: DomainException): List<String> {
        runCatching { handler.domainException(exception, request) }
        return log.lines()
    }

    private fun refused(reason: String) = "WARN Refused POST /loan-app/v1/users: $reason, user none"

    @Test
    fun saysWhichUserWasNotFound() {
        assertThat(lineFor(UserNotFoundException(99))).containsExactly(refused("USER_NOT_FOUND, id 99"))
    }

    @Test
    fun saysWhichUserIsAlreadyRegistered() {
        assertThat(lineFor(UserAlreadyRegisteredException(20))).containsExactly(refused("USER_ALREADY_REGISTERED, id 20"))
    }

    @Test
    fun saysThatTheEmailIsTakenWithoutWritingIt() {
        assertThat(lineFor(EmailAlreadyRegisteredException())).containsExactly(refused("EMAIL_ALREADY_REGISTERED"))
    }

    @Test
    fun isNotAnsweredUntilTheControllerIsBuilt() {
        assertThatThrownBy { handler.domainException(UserNotFoundException(99), request) }
            .isInstanceOf(UnsupportedOperationException::class.java)
    }
}
