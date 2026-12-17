-- Users (LOAN_APP-7). The id is not generated: the login application assigns it.
CREATE TABLE user (
    id           BIGINT       NOT NULL,
    first_name   VARCHAR(100) NOT NULL,
    last_name    VARCHAR(100) NOT NULL,
    age          INT          NOT NULL,
    -- Kept as typed. Unique whatever the capitals, but not whatever the accents.
    email        VARCHAR(254) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci NOT NULL,
    -- In cents.
    credit_limit BIGINT       NOT NULL,
    -- UTC, in whole seconds.
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_email UNIQUE (email),
    -- The checks repeat the rules of the domain, as a last defence.
    CONSTRAINT ck_user_age CHECK (age BETWEEN 18 AND 120),
    CONSTRAINT ck_user_credit_limit CHECK (credit_limit >= 0)
);

-- Merchants (LOAN_APP-7): the businesses that sell to customers. They are not users. Two can have the same name.
CREATE TABLE merchant (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100) NOT NULL,
    -- UTC, in whole seconds.
    created_at DATETIME     NOT NULL,
    PRIMARY KEY (id)
);
