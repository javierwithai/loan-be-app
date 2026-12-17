package com.javiermediavillavegas.loanapp.repository.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import java.time.Instant
import org.springframework.data.domain.Persistable

/**
 * The `user` table. It never leaves the repository. The id is assigned from outside, so the entity says itself
 * whether it is new: otherwise saving an id that exists would silently overwrite that user instead of failing.
 */
@Entity
@Table(name = "user")
class UserEntity : Persistable<Long> {

    @Id
    @field:Column(name = "id", nullable = false)
    var userId: Long = 0

    @field:Column(name = "first_name", nullable = false, length = 100)
    lateinit var firstName: String

    @field:Column(name = "last_name", nullable = false, length = 100)
    lateinit var lastName: String

    @field:Column(nullable = false)
    var age: Int = 0

    @field:Column(nullable = false, length = 254)
    lateinit var email: String

    @field:Column(name = "credit_limit", nullable = false)
    var creditLimit: Long = 0

    @field:Column(name = "created_at", nullable = false)
    lateinit var createdAt: Instant

    @Transient
    private var newEntity = true

    override fun getId(): Long = userId

    override fun isNew(): Boolean = newEntity

    @PostLoad
    @PostPersist
    fun markStored() {
        newEntity = false
    }
}
