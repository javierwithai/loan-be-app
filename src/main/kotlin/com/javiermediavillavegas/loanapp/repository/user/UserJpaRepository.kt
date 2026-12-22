package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import java.time.Instant
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

/** Spring Data access to the `user` table. Used only by [UserRepository]. */
interface UserJpaRepository : JpaRepository<UserEntity, Long> {

    /**
     * Inserts a user and lets the database give it the next id. It is a query of its own because an entity cannot both
     * take an id from outside and have the database generate it. Followed by [lastInsertedId], in the same transaction.
     */
    @Modifying
    @Query(
        value = """
            INSERT INTO user (first_name, last_name, age, email, credit_limit, created_at)
            VALUES (:firstName, :lastName, :age, :email, :creditLimit, :createdAt)
        """,
        nativeQuery = true,
    )
    @Suppress("LongParameterList")
    fun insertWithoutId(
        @Param("firstName") firstName: String,
        @Param("lastName") lastName: String,
        @Param("age") age: Int,
        @Param("email") email: String,
        @Param("creditLimit") creditLimit: Long,
        @Param("createdAt") createdAt: Instant,
    )

    /** The id the database gave to the last row this connection inserted. */
    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    fun lastInsertedId(): Long
}
