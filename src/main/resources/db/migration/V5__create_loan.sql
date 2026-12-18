-- Loans (LOAN_APP-9) and their installments. A loan is saved with its schedule as it was quoted and is never
-- recalculated, so it keeps a copy of the plan's terms instead of pointing to the plan.
CREATE TABLE loan (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    user_id          BIGINT      NOT NULL,
    merchant_id      BIGINT      NOT NULL,
    -- In cents: the purchase.
    amount           BIGINT      NOT NULL,
    start_date       DATE        NOT NULL,
    plan_code        VARCHAR(40) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    frequency        VARCHAR(16) NOT NULL,
    -- 1500 is 15.00%. 0 means no interest.
    apr_basis_points INT         NOT NULL,
    status           VARCHAR(16) NOT NULL,
    -- UTC, in whole seconds.
    created_at       DATETIME    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_loan_user FOREIGN KEY (user_id) REFERENCES user (id),
    CONSTRAINT fk_loan_merchant FOREIGN KEY (merchant_id) REFERENCES merchant (id),
    -- The checks repeat the rules of the domain, as a last defence.
    CONSTRAINT ck_loan_amount CHECK (amount > 0),
    -- The loans of a user, newest first.
    INDEX ix_loan_user_created_at (user_id, created_at)
);

CREATE TABLE installment (
    loan_id   BIGINT      NOT NULL,
    -- From 1, in the order of the schedule.
    number    INT         NOT NULL,
    due_date  DATE        NOT NULL,
    -- In cents: the part that pays the purchase, and the interest.
    principal BIGINT      NOT NULL,
    interest  BIGINT      NOT NULL,
    -- Null: the state has no meaning (yet). The loan state on a date records it here.
    state     VARCHAR(16) NULL,
    PRIMARY KEY (loan_id, number),
    CONSTRAINT fk_installment_loan FOREIGN KEY (loan_id) REFERENCES loan (id),
    CONSTRAINT ck_installment_number CHECK (number >= 1),
    CONSTRAINT ck_installment_principal CHECK (principal > 0),
    CONSTRAINT ck_installment_interest CHECK (interest >= 0),
    CONSTRAINT ck_installment_state CHECK (state IN ('PAID', 'NOT_PAID'))
);
