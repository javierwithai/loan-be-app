package com.javiermediavillavegas.loanapp.repository.smoke.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

/**
 * Test-only JPA entity mapped to the test-only smoke_entity table. Proves the JPA + Flyway + MySQL setup works. The
 * no-arg constructor JPA requires is added by the compiler's "jpa" plugin.
 */
@Entity
@Table(name = "smoke_entity")
class SmokeEntity(@field:Column(nullable = false, length = 100) val name: String) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}
