-- Replaces all Credora domain records and resets identities in a dedicated development database.
-- Before running, explicitly opt in on this connection with SET credora.allow_seed_reset = 'on'.
BEGIN;
SET LOCAL TIME ZONE 'UTC';

DO $$
BEGIN
    IF current_database() NOT IN ('credora_dev', 'credora_test')
            OR current_setting('credora.allow_seed_reset', true) IS DISTINCT FROM 'on' THEN
        RAISE EXCEPTION 'Seed reset requires credora_dev or credora_test and credora.allow_seed_reset = on';
    END IF;
END $$;

TRUNCATE TABLE wallet_transactions, payments, purchases, wallets, installments,
    credit_facilities, credit_applications, merchants, financiers,
    role_permission, user_role, permission, role, user_credential, users RESTART IDENTITY;

INSERT INTO users (id, first_name, last_name, national_id, username, mobile, email, status, created_at, updated_at)
SELECT n,
       (ARRAY['Avery','Blair','Casey','Drew','Ellis','Frankie','Harper','Indigo','Jamie','Kai'])[(n - 1) % 10 + 1],
       (ARRAY['Alder','Brook','Cedar','Dale','Ember'])[(n - 1) / 10 + 1],
       'SIM-' || lpad(n::text, 4, '0'), 'customer' || lpad(n::text, 2, '0'),
       '+120255501' || lpad(n::text, 2, '0'),
       'customer' || lpad(n::text, 2, '0') || '@example.test',
       CASE WHEN n IN (6, 48) THEN 'SUSPENDED' ELSE 'ACTIVE' END,
       CURRENT_TIMESTAMP - interval '365 days', CURRENT_TIMESTAMP - interval '1 day'
FROM generate_series(1, 50) n;

-- Development login for three active accounts and a suspended account for negative tests.
INSERT INTO user_credential (user_id, password_hash)
SELECT id,
       '$2b$12$ow2zB0Cfp0IQ3fK7VirmLu5J6dswHTIRvvknfLUwtPwdIkFn.IOQu' -- credora-demo
FROM users WHERE id IN (1, 2, 3, 6);

INSERT INTO role (code) VALUES ('CUSTOMER'), ('DIRECTORY'), ('SUPPORT');

INSERT INTO permission (code, audience) VALUES
    ('user:read', 'credora-core'),
    ('wallet:read', 'credora-core'),
    ('wallet-transaction:read', 'credora-core'),
    ('credit-application:read', 'credora-core'),
    ('credit-facility:read', 'credora-core'),
    ('installment:read', 'credora-core'),
    ('payment:read', 'credora-core'),
    ('purchase:read', 'credora-core'),
    ('merchant:read', 'credora-core'),
    ('financier:read', 'credora-core'),
    ('customer:inspect', 'credora-core'),
    ('ai:chat', 'credora-ai'),
    ('mcp:access', 'credora-mcp');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r CROSS JOIN permission p
WHERE (r.code = 'CUSTOMER' AND p.code IN (
    'user:read', 'wallet:read', 'wallet-transaction:read', 'credit-application:read',
    'credit-facility:read', 'installment:read', 'payment:read', 'purchase:read', 'merchant:read'))
   OR (r.code = 'DIRECTORY' AND p.code IN ('merchant:read', 'financier:read'))
   OR (r.code = 'SUPPORT' AND p.code IN ('user:read', 'customer:inspect'));

INSERT INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM users u CROSS JOIN role r
WHERE (r.code = 'CUSTOMER' AND u.id <> 2)
   OR (r.code = 'DIRECTORY' AND u.id IN (2, 3));

INSERT INTO financiers (id, name, code, status) VALUES
    (1, 'Silver Elm Finance', 'SEF', 'ACTIVE'),
    (2, 'North Harbor Capital', 'NHC', 'ACTIVE'),
    (3, 'Crescent Field Lending', 'CFL', 'ACTIVE'),
    (4, 'Willow Bridge Credit', 'WBC', 'ACTIVE'),
    (5, 'Old Mill Funding', 'OMF', 'INACTIVE');

INSERT INTO merchants (id, name, code, category, address, status)
SELECT n, name, 'M' || lpad(n::text, 3, '0'),
       (ARRAY['ELECTRONICS','HOME','HEALTH','SPORTS','EDUCATION'])[(n - 1) % 5 + 1],
       n || ' Example Way, Fictional City', CASE WHEN n >= 19 THEN 'INACTIVE' ELSE 'ACTIVE' END
FROM unnest(ARRAY[
    'Aurora Electronics', 'Birch Home Studio', 'Clover Health Supply', 'Driftwood Sports',
    'Evergreen Learning', 'Fern Tech', 'Grove Furnishings', 'Hearth Wellness', 'Ivy Outfitters',
    'Juniper Books', 'Kestrel Computing', 'Linden Living', 'Maple Optical', 'Nettle Cycles',
    'Orchard School Supply', 'Pine Audio', 'Quartz Kitchen', 'Reed Dental', 'Spruce Fitness',
    'Thistle Study Shop'
]) WITH ORDINALITY AS merchant(name, n);

-- Facilities 1–40 belong to the same-numbered user. Facilities 41–60 give users 1–20 a second facility.
INSERT INTO credit_applications (
    id, user_id, financier_id, requested_amount, installment_count, status, rejection_reason, created_at, updated_at
)
SELECT n,
       CASE WHEN n <= 40 THEN n WHEN n <= 60 THEN n - 40
            WHEN n = 63 THEN 49 ELSE (n - 61) % 49 + 1 END,
       CASE WHEN n <= 60 THEN (n - 1) % 4 + 1 ELSE (n - 1) % 5 + 1 END,
       CASE WHEN n <= 60 THEN 1000 ELSE 500 + n * 10 END,
       10,
       CASE WHEN n <= 60 THEN 'APPROVED' WHEN n % 3 = 1 THEN 'REJECTED'
            WHEN n % 3 = 2 THEN 'APPROVED' ELSE 'PENDING' END,
       CASE WHEN n > 60 AND n % 3 = 1 THEN 'Requested amount exceeds the simulation affordability limit' END,
       CURRENT_TIMESTAMP - interval '120 days', CURRENT_TIMESTAMP - interval '105 days'
FROM generate_series(1, 100) n;

INSERT INTO credit_facilities (
    id, user_id, financier_id, credit_application_id, allocated_amount, available_amount, activated_at,
    status, created_at, updated_at
)
SELECT id, user_id, financier_id, id, requested_amount, requested_amount,
       CURRENT_TIMESTAMP - interval '100 days',
       CASE WHEN id IN (2, 42) THEN 'CLOSED' ELSE 'ACTIVE' END,
       CURRENT_TIMESTAMP - interval '100 days', CURRENT_TIMESTAMP - interval '1 day'
FROM credit_applications WHERE id <= 60;

INSERT INTO wallets (id, user_id, balance, version, created_at, updated_at)
SELECT id, id, 0, 0, created_at, CURRENT_TIMESTAMP - interval '1 day' FROM users;

INSERT INTO installments (
    id, credit_facility_id, installment_number, amount, paid_amount, due_date, status, created_at, updated_at
)
SELECT f.id * 100 + n, f.id, n, 100, 0,
       CURRENT_DATE + n * 30 + CASE WHEN f.id IN (5, 41, 45) THEN 5 ELSE -95 END,
       'UNPAID', f.activated_at, CURRENT_TIMESTAMP - interval '1 day'
FROM credit_facilities f CROSS JOIN generate_series(1, 10) n;

-- Attempt 1 succeeds on every installment for the two repaid facilities and on installments 1–2 elsewhere.
-- Separate failed and pending attempts exercise troubleshooting without changing amounts paid.
WITH attempts AS (
    SELECT i.*, a.attempt, a.payment_status
    FROM installments i
    CROSS JOIN LATERAL (
        SELECT 1, 'SUCCESSFUL'
        WHERE i.credit_facility_id IN (2, 42) OR i.installment_number <= 2
        UNION ALL SELECT 2, 'FAILED' WHERE i.installment_number IN (2, 4)
        UNION ALL SELECT 3, 'PENDING' WHERE i.installment_number IN (3, 5) AND i.credit_facility_id NOT IN (2, 42)
    ) AS a(attempt, payment_status)
), payment_details AS (
    SELECT *,
           CASE WHEN (attempt = 2 AND installment_number = 2) OR (attempt = 1 AND installment_number <= 2
                    AND (credit_facility_id = 1 OR credit_facility_id % 7 = 0))
                THEN 'WALLET' WHEN installment_number % 2 = 0 THEN 'CARD' ELSE 'BANK_TRANSFER' END AS payment_method
    FROM attempts
)
INSERT INTO payments (
    id, installment_id, amount, method, status, reference_number, failure_reason, paid_at, created_at, updated_at
)
SELECT id * 10 + attempt, id,
       CASE WHEN attempt = 1 AND installment_number = 2 AND credit_facility_id NOT IN (2, 42)
            THEN 50 ELSE amount END,
       payment_method, payment_status, 'PAY-' || id || '-' || attempt,
       CASE WHEN attempt = 2 AND installment_number = 2 THEN 'Insufficient wallet funds'
            WHEN attempt = 2 THEN 'Card issuer declined the payment' END,
       CASE WHEN attempt = 1 THEN CURRENT_TIMESTAMP - interval '10 days' END,
       CURRENT_TIMESTAMP - CASE attempt WHEN 1 THEN interval '10 days'
                                        WHEN 2 THEN CASE WHEN installment_number = 2 THEN interval '25 days'
                                                         ELSE interval '12 days' END
                                        ELSE interval '1 day' END,
       CURRENT_TIMESTAMP - interval '1 day'
FROM payment_details;

WITH paid AS (
    SELECT installment_id, sum(amount) AS total FROM payments WHERE status = 'SUCCESSFUL' GROUP BY installment_id
)
UPDATE installments i
SET paid_amount = paid.total, status = CASE WHEN paid.total = i.amount THEN 'PAID' ELSE 'PARTIALLY_PAID' END
FROM paid WHERE i.id = paid.installment_id;

-- Seven deposit attempts per funded or unverified wallet, and a debit for each successful wallet payment.
INSERT INTO wallet_transactions (id, wallet_id, amount, type, status, reference_id, description, created_at, updated_at)
SELECT w.id * 100 + n, w.id,
       CASE WHEN w.id = 1 AND n = 1 THEN 950 WHEN w.id = 21 AND n = 1 THEN 1000 ELSE 50 END,
       'DEPOSIT',
       CASE WHEN n = 6 OR (w.id = 5 AND n % 2 = 1) THEN 'FAILED'
            WHEN n = 7 OR w.id = 5 THEN 'PENDING' ELSE 'SUCCESSFUL' END,
       'DEP-' || w.id || '-' || n,
       CASE WHEN n = 6 OR (w.id = 5 AND n % 2 = 1) THEN 'Bank declined deposit'
            WHEN n = 7 OR w.id = 5 THEN 'Awaiting bank confirmation' ELSE 'Bank transfer deposit' END,
       CURRENT_TIMESTAMP - (20 - n) * interval '1 day', CURRENT_TIMESTAMP - interval '12 days'
FROM wallets w CROSS JOIN generate_series(1, 7) n WHERE w.user_id <> 50;

INSERT INTO wallet_transactions (
    id, wallet_id, amount, type, status, reference_id, description, payment_id, created_at, updated_at
)
SELECT 100000 + p.id, w.id, p.amount, 'DEBIT', p.status, p.reference_number, 'Installment repayment',
       p.id, p.paid_at, p.paid_at
FROM payments p
JOIN installments i ON i.id = p.installment_id
JOIN credit_facilities f ON f.id = i.credit_facility_id
JOIN wallets w ON w.user_id = f.user_id
WHERE p.status = 'SUCCESSFUL' AND p.method = 'WALLET';

WITH balances AS (
    SELECT wallet_id, sum(CASE WHEN type = 'DEPOSIT' THEN amount ELSE -amount END) AS balance
    FROM wallet_transactions WHERE status = 'SUCCESSFUL' GROUP BY wallet_id
)
UPDATE wallets w SET balance = b.balance FROM balances b WHERE b.wallet_id = w.id;

INSERT INTO purchases (
    id, credit_facility_id, merchant_id, amount, reference_number, status, purchased_at, created_at, updated_at
)
SELECT f.id * 10 + n, f.id, (f.id + n - 2) % 18 + 1,
       CASE WHEN f.id = 1 AND n = 1 THEN 400 WHEN f.id = 1 AND n = 2 THEN 600
            WHEN n = 1 THEN 100 WHEN n = 2 THEN 150 ELSE 80 END,
       'PUR-' || f.id || '-' || n,
       CASE WHEN n <= 2 THEN 'COMPLETED' WHEN n = 3 THEN 'FAILED'
            WHEN f.id % 2 = 0 THEN 'CANCELLED' ELSE 'PENDING' END,
       CASE WHEN n <= 2 THEN CURRENT_TIMESTAMP - (20 - n) * interval '1 day' END,
       CURRENT_TIMESTAMP - (20 - n) * interval '1 day', CURRENT_TIMESTAMP - interval '1 day'
FROM credit_facilities f CROSS JOIN generate_series(1, 4) n WHERE f.id NOT IN (3, 43);

WITH spent AS (
    SELECT credit_facility_id, sum(amount) AS total FROM purchases WHERE status = 'COMPLETED' GROUP BY credit_facility_id
)
UPDATE credit_facilities f SET available_amount = f.allocated_amount - spent.total
FROM spent WHERE f.id = spent.credit_facility_id;

-- Explicit IDs make scenarios reproducible. Leave each identity ready for subsequent fixture inserts.
DO $$
DECLARE
    table_name text;
    next_id bigint;
BEGIN
    FOREACH table_name IN ARRAY ARRAY['users','financiers','merchants','credit_applications',
            'credit_facilities','installments','wallets','payments','wallet_transactions','purchases']
    LOOP
        EXECUTE format('SELECT coalesce(max(id), 0) + 1 FROM %I', table_name) INTO next_id;
        EXECUTE format('ALTER TABLE %I ALTER COLUMN id RESTART WITH %s', table_name, next_id);
    END LOOP;
END $$;

COMMIT;
