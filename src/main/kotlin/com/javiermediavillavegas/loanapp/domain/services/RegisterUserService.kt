package com.javiermediavillavegas.loanapp.domain.services

import com.javiermediavillavegas.loanapp.domain.model.DefaultCreditLimit
import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import com.javiermediavillavegas.loanapp.domain.validators.UserValidator
import java.time.Clock
import java.time.Instant
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Registers users. */
@Service
@Transactional
class RegisterUserService(
    private val saveUser: SaveUser,
    private val userValidator: UserValidator,
    private val defaultCreditLimit: DefaultCreditLimit,
    private val clock: Clock,
) : RegisterUser {

    override fun register(input: RegisterUser.Input): RegisterUser.Output {
        val values = input.values
        userValidator.validate(values)
        val user = NewUser(
            id = input.userId,
            firstName = values.firstName,
            lastName = values.lastName,
            age = values.age,
            email = values.email,
            creditLimit = defaultCreditLimit.cents,
            createdAt = Instant.now(clock),
        )
        val saved = saveUser.save(SaveUser.Input(user))
        LOG.info("User {} registered", saved.user.id)
        return RegisterUser.Output(saved.user)
    }

    private companion object {
        val LOG = LoggerFactory.getLogger(RegisterUserService::class.java)
    }
}
