package com.javiermediavillavegas.loanapp.controller.adapter

import com.javiermediavillavegas.loanapp.controller.dto.RegisterUserRequest
import com.javiermediavillavegas.loanapp.controller.dto.UserResponse
import com.javiermediavillavegas.loanapp.domain.model.User
import com.javiermediavillavegas.loanapp.domain.model.UserValues
import com.javiermediavillavegas.loanapp.domain.services.inports.RegisterUser
import java.math.BigDecimal
import org.springframework.stereotype.Component

/** Turns the controller's DTOs into what the domain uses, and the domain's users into DTOs. */
@Component
class UserAdapter {

    /**
     * The request must have been validated: none of its fields but the id is null and the age is whole, which is why
     * `!!` is safe here. An age beyond what a number of the domain can hold is cut to the nearest one that can: the
     * domain refuses it anyway, with the sentence of an age out of range.
     */
    fun toRegisterInput(request: RegisterUserRequest): RegisterUser.Input =
        RegisterUser.Input(
            userId = request.id,
            values = UserValues(
                firstName = request.firstName!!,
                lastName = request.lastName!!,
                age = toInt(request.age!!),
                email = request.email!!,
            ),
        )

    fun toResponse(user: User): UserResponse =
        UserResponse(
            id = user.id,
            firstName = user.firstName,
            lastName = user.lastName,
            age = user.age,
            email = user.email,
            creditLimit = user.creditLimit,
            createdAt = user.createdAt,
        )

    private fun toInt(age: BigDecimal): Int =
        when {
            age > BigDecimal(Int.MAX_VALUE) -> Int.MAX_VALUE
            age < BigDecimal(Int.MIN_VALUE) -> Int.MIN_VALUE
            else -> age.intValueExact()
        }
}
