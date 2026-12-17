package com.javiermediavillavegas.loanapp.controller.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** A user, as clients read it. */
@Schema(description = "A user of the platform.")
data class UserResponse(
    @field:Schema(example = "20")
    val id: Long,
    @field:Schema(example = "Ana")
    val firstName: String,
    @field:Schema(example = "García")
    val lastName: String,
    @field:Schema(description = "As given at registration.", example = "30")
    val age: Int,
    @field:Schema(example = "ana@example.com")
    val email: String,
    @field:Schema(description = "In cents.", example = "150000")
    val creditLimit: Long,
    @field:Schema(description = "When it was registered, in UTC.", example = "2026-12-17T10:15:30Z")
    val createdAt: Instant,
)
