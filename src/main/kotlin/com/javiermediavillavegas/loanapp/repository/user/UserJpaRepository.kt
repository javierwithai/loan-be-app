package com.javiermediavillavegas.loanapp.repository.user

import com.javiermediavillavegas.loanapp.repository.user.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Spring Data access to the `user` table. Used only by [UserRepository]. */
interface UserJpaRepository : JpaRepository<UserEntity, Long>
