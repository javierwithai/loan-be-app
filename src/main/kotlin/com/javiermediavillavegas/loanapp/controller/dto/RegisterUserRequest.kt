package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

/**
 * What the login application sends to register a user. Every field can be null here so that a missing one can be told
 * apart and reported; the validator then makes sure none is.
 */
@Schema(description = "A user to register.")
data class RegisterUserRequest(
    @field:Schema(description = "The user's id, assigned by the login application.", example = "20")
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
