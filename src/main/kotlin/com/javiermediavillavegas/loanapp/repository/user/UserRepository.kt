package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.SaveUser
import com.javiermediavillavegas.loanapp.repository.user.adapter.UserEntityAdapter
import java.sql.SQLIntegrityConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository

/** Stores and finds users in the database. */
@Repository
class UserRepository(
    private val jpaRepository: UserJpaRepository,
    private val adapter: UserEntityAdapter,
) : SaveUser, FindUser {

    override fun save(input: SaveUser.Input): SaveUser.Output {
        val newUser = input.user
        val userId = newUser.id
        val saved = if (userId == null) saveAssigningTheId(newUser) else saveWithTheId(newUser, userId)
        return SaveUser.Output(saved)
    }

    private fun saveWithTheId(newUser: NewUser, userId: Long): User =
        try {
            adapter.toModel(jpaRepository.saveAndFlush(adapter.toEntity(newUser, userId)))
        } catch (exception: DataIntegrityViolationException) {
            throw refusal(exception, userId)
        }

    private fun saveAssigningTheId(newUser: NewUser): User {
        val user = adapter.truncated(newUser)
        try {
            jpaRepository.insertWithoutId(
                user.firstName, user.lastName, user.age, user.email, user.creditLimit, user.createdAt,
            )
        } catch (exception: DataIntegrityViolationException) {
            throw emailRefusal(exception)
        }
        return adapter.toModel(user, jpaRepository.lastInsertedId())
    }

    override fun find(input: FindUser.Input): FindUser.Output =
        FindUser.Output(jpaRepository.findById(input.userId).orElse(null)?.let(adapter::toModel))

    /**
     * What the domain calls the error: a duplicate key is told apart by the key's name, which ends MySQL's message.
     * MySQL checks the primary key first, so a user whose id and email are both taken is told about the id. Anything
     * else is returned as it is.
     */
    private fun refusal(exception: DataIntegrityViolationException, userId: Long): RuntimeException =
        if (duplicateKey(exception).endsWith(ID_KEY)) {
            UserAlreadyRegisteredException(userId)
        } else {
            emailRefusal(exception)
        }

    /** A user with no id given cannot duplicate an id, so only the email is told apart. */
    private fun emailRefusal(exception: DataIntegrityViolationException): RuntimeException =
        if (duplicateKey(exception).endsWith(EMAIL_KEY)) EmailAlreadyRegisteredException() else exception

    private fun duplicateKey(exception: DataIntegrityViolationException): String =
        generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<SQLIntegrityConstraintViolationException>()
            .firstOrNull { it.errorCode == DUPLICATE_KEY }
            ?.message
            .orEmpty()

    private companion object {
        const val DUPLICATE_KEY = 1062
        const val ID_KEY = "PRIMARY'"
        const val EMAIL_KEY = "uk_user_email'"
    }
}
