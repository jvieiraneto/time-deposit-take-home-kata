-- Demo data, loaded by default (application.yml) and left out by the tests: one deposit on each side of every
-- interest limit. Repeatable: Flyway runs it again when it changes, and rows already there are kept as they are.
INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
    (1, 'basic',   30,  1000.00),
    (2, 'basic',   31,  1000.00),
    (3, 'student', 365, 2000.00),
    (4, 'student', 366, 2000.00),
    (5, 'premium', 45,  5000.00),
    (6, 'premium', 46,  5000.00)
ON CONFLICT (id) DO NOTHING;

INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
    (1, 2, 100.00, '2026-10-01'),
    (2, 2,  50.00, '2026-11-01'),
    (3, 6, 250.00, '2026-11-15')
ON CONFLICT (id) DO NOTHING;
