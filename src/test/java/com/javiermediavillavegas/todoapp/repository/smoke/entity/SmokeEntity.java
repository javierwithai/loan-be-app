package com.javiermediavillavegas.todoapp.repository.smoke.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Test-only JPA entity mapped to the test-only smoke_entity table. Proves the JPA + Flyway + MySQL setup works. */
@Entity
@Table(name = "smoke_entity")
public class SmokeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Required by JPA. */
    protected SmokeEntity() {
    }

    public SmokeEntity(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
