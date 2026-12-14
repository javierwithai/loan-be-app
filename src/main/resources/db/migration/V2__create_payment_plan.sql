-- Payment plans (LOAN_APP-2): the options a customer can choose to split a purchase. Plans are never edited or
-- deleted, only retired, so loans made later can keep the terms they were made with.
CREATE TABLE payment_plan (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    -- Capitals are the canonical form (the domain only accepts those). Case-insensitive, so pay_in_4 can never live next
    -- to PAY_IN_4.
    code              VARCHAR(40)  CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    name              VARCHAR(100) NOT NULL,
    installments      INT          NOT NULL,
    frequency         VARCHAR(16)  NOT NULL,
    -- 1500 is 15.00%. 0 means no interest.
    apr_basis_points  INT          NOT NULL,
    -- In cents, both included.
    min_amount        BIGINT       NOT NULL,
    max_amount        BIGINT       NOT NULL,
    status            VARCHAR(16)  NOT NULL,
    -- UTC, in whole seconds.
    created_at        DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_plan_code UNIQUE (code),
    -- The checks repeat the rules of the domain (PaymentPlanValidator): a last defence, so that no bug or manual change
    -- can store, for example, a negative rate.
    CONSTRAINT ck_payment_plan_installments CHECK (installments BETWEEN 1 AND 60),
    CONSTRAINT ck_payment_plan_apr CHECK (apr_basis_points BETWEEN 0 AND 3600),
    CONSTRAINT ck_payment_plan_amounts CHECK (min_amount > 0 AND max_amount > min_amount),
    CONSTRAINT ck_payment_plan_frequency CHECK (frequency IN ('BIWEEKLY', 'MONTHLY')),
    CONSTRAINT ck_payment_plan_status CHECK (status IN ('ACTIVE', 'RETIRED'))
);
