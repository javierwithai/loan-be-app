package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

/**
 * What the login application sends to register a user. Every field can be null here so that a missing one can be told
 * apart and reported; the validator then makes sure none is, except the id, which is optional.
 */
@Schema(description = "A user to register.")
data class RegisterUserRequest(
    @field:Schema(
        description = "The id to register the user with. Optional: without it, the service assigns the next " +
            "free one, always above 500.",
        example = "20",
        nullable = true,
    )
    val id: Long?,
    @field:Schema(example = "Ana")
    val firstName: String?,
    @field:Schema(example = "García")
    val lastName: String?,
    // A decimal, so that 18.5 can be told from 18 instead of being silently cut.
    @field:Schema(description = "In years, a whole number from 18 to 120.", type = "integer", example = "30")
    val age: BigDecimal?,
    @field:Schema(example = "ana@example.com")
    val email: String?,
)
