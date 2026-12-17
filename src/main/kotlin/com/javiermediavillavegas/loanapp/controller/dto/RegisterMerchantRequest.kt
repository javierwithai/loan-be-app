package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema

/**
 * What an operator sends to register a merchant. The field can be null here so that a missing one can be told apart and
 * reported; the validator then makes sure it is not.
 */
@Schema(description = "A merchant to register.")
data class RegisterMerchantRequest(
    @field:Schema(description = "At most 100 characters, no emojis.", example = "Book Store")
    val name: String?,
)
