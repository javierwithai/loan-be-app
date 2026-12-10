package com.javiermediavillavegas.loanapp.repository.smoke;

import com.javiermediavillavegas.loanapp.repository.smoke.entity.SmokeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Test-only Spring Data repository for {@link SmokeEntity}. */
public interface SmokeRepository extends JpaRepository<SmokeEntity, Long> {
}
