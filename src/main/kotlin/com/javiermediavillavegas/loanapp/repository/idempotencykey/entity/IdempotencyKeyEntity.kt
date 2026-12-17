package com.javiermediavillavegas.loanapp.repository.idempotencykey.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable

/**
 * The `idempotency_key` table. It never leaves the repository. The id is the key, assigned from outside, so the entity
 * says itself whether it is new: otherwise saving a key that exists would silently go on instead of failing.
 */
@Entity
@Table(name = "idempotency_key")
class IdempotencyKeyEntity() : Persistable<String> {

    constructor(keyValue: String) : this() {
        this.keyValue = keyValue
    }

    @Id
    @field:Column(name = "key_value", nullable = false, length = 64)
    lateinit var keyValue: String

    @Transient
    private var newEntity = true

    override fun getId(): String = keyValue

    override fun isNew(): Boolean = newEntity

    @PostLoad
    @PostPersist
    fun markStored() {
        newEntity = false
    }
}
