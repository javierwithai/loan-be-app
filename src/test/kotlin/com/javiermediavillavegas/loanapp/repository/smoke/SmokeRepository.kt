package com.javiermediavillavegas.loanapp.repository.smoke

import com.javiermediavillavegas.loanapp.repository.smoke.entity.SmokeEntity
import org.springframework.data.jpa.repository.JpaRepository

/** Test-only Spring Data repository for [SmokeEntity]. */
interface SmokeRepository : JpaRepository<SmokeEntity, Long>
