package com.javiermediavillavegas.loanapp.repository.user.adapter

import com.javiermediavillavegas.loanapp.domain.model.NewUser
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import java.time.temporal.ChronoUnit
import org.springframework.stereotype.Component

/** Turns [UserEntity] into the domain model and back. */
@Component
class UserEntityAdapter {

    fun toModel(entity: UserEntity): User =
        User(
            id = entity.id,
            firstName = entity.firstName,
            lastName = entity.lastName,
            age = entity.age,
            email = entity.email,
            creditLimit = entity.creditLimit,
            createdAt = entity.createdAt,
        )

    /** The user as it will be stored, with the date cut to whole seconds, as the column keeps them. */
    fun truncated(user: NewUser): NewUser = user.copy(createdAt = user.createdAt.truncatedTo(ChronoUnit.SECONDS))

    /** The user stored under the id the database assigned. */
    fun toModel(user: NewUser, id: Long): User =
        User(id, user.firstName, user.lastName, user.age, user.email, user.creditLimit, user.createdAt)

    /** The date is cut to whole seconds (not rounded up), as the column keeps them. */
    fun toEntity(user: NewUser, id: Long): UserEntity =
        UserEntity().apply {
            userId = id
            firstName = user.firstName
            lastName = user.lastName
            age = user.age
            email = user.email
            creditLimit = user.creditLimit
            createdAt = user.createdAt.truncatedTo(ChronoUnit.SECONDS)
        }
}
