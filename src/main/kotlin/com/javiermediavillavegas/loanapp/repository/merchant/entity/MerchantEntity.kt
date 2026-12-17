package com.javiermediavillavegas.loanapp.repository.merchant.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/** The `merchant` table. It never leaves the repository. */
@Entity
@Table(name = "merchant")
class MerchantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @field:Column(nullable = false, length = 100)
    lateinit var name: String

    @field:Column(name = "created_at", nullable = false)
    lateinit var createdAt: Instant
}
