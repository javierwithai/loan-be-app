-- Test-only table for the database smoke tests (template_init_spec/init_plan.md, steps 20-22). Never part of the
-- production schema: this location is only added to Flyway by TestcontainersConfiguration.
-- Repeatable (R__) instead of versioned so it can never collide with a production version number (V2, V3, ...).
CREATE TABLE IF NOT EXISTS smoke_entity (
    id   BIGINT       NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id)
);
