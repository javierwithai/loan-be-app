package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** A merchant, as clients read it. */
@Schema(description = "A business that sells to customers. It is not a user.")
data class MerchantResponse(
    @field:Schema(example = "5")
    val id: Long,
    @field:Schema(example = "Book Store")
    val name: String,
    @field:Schema(description = "When it was registered, in UTC.", example = "2026-12-17T10:15:30Z")
    val createdAt: Instant,
)
