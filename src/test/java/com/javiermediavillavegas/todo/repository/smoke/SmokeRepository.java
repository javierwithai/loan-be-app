package com.javiermediavillavegas.todo.repository.smoke;

import com.javiermediavillavegas.todo.repository.smoke.entity.SmokeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Test-only Spring Data repository for {@link SmokeEntity}. */
public interface SmokeRepository extends JpaRepository<SmokeEntity, Long> {
}
