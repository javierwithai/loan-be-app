package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.domain.exception.EmailAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.exception.UserAlreadyRegisteredException
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUser
import com.javiermediavillavegas.loanapp.domain.services.outports.FindUsers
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
) : SaveUser, FindUser, FindUsers {

    override fun save(input: SaveUser.Input): SaveUser.Output {
        val saved = try {
            jpaRepository.saveAndFlush(adapter.toEntity(input.user))
        } catch (exception: DataIntegrityViolationException) {
            throw refusal(exception, input.user.id)
        }
        return SaveUser.Output(adapter.toModel(saved))
    }

    override fun find(input: FindUser.Input): FindUser.Output =
        FindUser.Output(jpaRepository.findById(input.userId).orElse(null)?.let(adapter::toModel))

    // TODO(2026-12-21, Javier) LOAN_APP-13: implemented in Repositories
    override fun findAll(input: FindUsers.Input): FindUsers.Output = throw UnsupportedOperationException()

    /**
     * What the domain calls the error: a duplicate key is told apart by the key's name, which ends MySQL's message.
     * MySQL checks the primary key first, so a user whose id and email are both taken is told about the id. Anything
     * else is returned as it is.
     */
    private fun refusal(exception: DataIntegrityViolationException, userId: Long): RuntimeException {
        val duplicate = generateSequence<Throwable>(exception) { it.cause }
            .filterIsInstance<SQLIntegrityConstraintViolationException>()
            .firstOrNull { it.errorCode == DUPLICATE_KEY }
            ?.message
            .orEmpty()
        return when {
            duplicate.endsWith(ID_KEY) -> UserAlreadyRegisteredException(userId)
            duplicate.endsWith(EMAIL_KEY) -> EmailAlreadyRegisteredException()
            else -> exception
        }
    }

    private companion object {
        const val DUPLICATE_KEY = 1062
        const val ID_KEY = "PRIMARY'"
        const val EMAIL_KEY = "uk_user_email'"
    }
}
