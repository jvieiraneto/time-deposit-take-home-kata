-- The README names (timeDeposits.planType, withdrawals.timeDepositId) are the logical model. PostgreSQL folds
-- unquoted names to lower case, so the tables follow its snake_case convention; the API keeps the README's names.
-- Every README column is required, so invalid rows (a null plan type or balance) never reach the calculator.

CREATE TABLE time_deposits (
    id        INTEGER        PRIMARY KEY,
    plan_type TEXT           NOT NULL,
    days      INTEGER        NOT NULL,
    -- 15 significant digits is what a double holds exactly, so a balance survives the trip through the legacy
    -- calculator's double; scale 2 is cents, as the calculator rounds interest to cents.
    balance   NUMERIC(15, 2) NOT NULL
);

CREATE TABLE withdrawals (
    id              INTEGER        PRIMARY KEY,
    time_deposit_id INTEGER        NOT NULL REFERENCES time_deposits (id),
    amount          NUMERIC(15, 2) NOT NULL,
    date            DATE           NOT NULL
);

-- PostgreSQL does not index foreign keys; loading the withdrawals of the deposits filters on this column.
CREATE INDEX withdrawals_time_deposit_id_idx ON withdrawals (time_deposit_id);
