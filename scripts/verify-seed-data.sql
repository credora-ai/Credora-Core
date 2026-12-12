-- Read-only verification. Run with psql -v ON_ERROR_STOP=1 so failures produce a nonzero exit.
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SET LOCAL TIME ZONE 'UTC';

DO $$
DECLARE
    target record;
    actual bigint;
BEGIN
    FOR target IN SELECT * FROM (VALUES
        ('role', 3), ('permission', 13), ('user_role', 51), ('role_permission', 13), ('user_credential', 4),
        ('users', 50), ('financiers', 5), ('credit_applications', 100),
        ('credit_facilities', 60), ('installments', 500), ('wallets', 50),
        ('wallet_transactions', 300), ('payments', 250), ('merchants', 20), ('purchases', 200)
    ) AS counts(table_name, minimum)
    LOOP
        EXECUTE format('SELECT count(*) FROM %I', target.table_name) INTO actual;
        IF actual < target.minimum THEN
            RAISE EXCEPTION '% has % rows, expected at least %', target.table_name, actual, target.minimum;
        END IF;
        RAISE NOTICE '% has % rows', target.table_name, actual;
    END LOOP;

    IF EXISTS (SELECT FROM credit_applications a
               LEFT JOIN users u ON u.id = a.user_id LEFT JOIN financiers f ON f.id = a.financier_id
               WHERE u.id IS NULL OR f.id IS NULL)
        OR EXISTS (SELECT FROM credit_facilities c
                   LEFT JOIN credit_applications a ON a.id = c.credit_application_id
                   LEFT JOIN users u ON u.id = c.user_id LEFT JOIN financiers f ON f.id = c.financier_id
                   WHERE a.id IS NULL OR u.id IS NULL OR f.id IS NULL
                      OR (a.user_id, a.financier_id) IS DISTINCT FROM (c.user_id, c.financier_id))
        OR EXISTS (SELECT FROM installments i LEFT JOIN credit_facilities c ON c.id = i.credit_facility_id WHERE c.id IS NULL)
        OR EXISTS (SELECT FROM wallets w LEFT JOIN users u ON u.id = w.user_id WHERE u.id IS NULL)
        OR EXISTS (SELECT FROM users u LEFT JOIN wallets w ON w.user_id = u.id WHERE w.id IS NULL)
        OR EXISTS (SELECT FROM wallet_transactions t LEFT JOIN wallets w ON w.id = t.wallet_id
                   LEFT JOIN payments p ON p.id = t.payment_id
                   WHERE w.id IS NULL OR (t.payment_id IS NOT NULL AND p.id IS NULL))
        OR EXISTS (SELECT FROM payments p LEFT JOIN installments i ON i.id = p.installment_id WHERE i.id IS NULL)
        OR EXISTS (SELECT FROM purchases p LEFT JOIN merchants m ON m.id = p.merchant_id
                   LEFT JOIN credit_facilities c ON c.id = p.credit_facility_id WHERE m.id IS NULL OR c.id IS NULL)
    THEN
        RAISE EXCEPTION 'Foreign key, facility ownership or customer wallet coverage failed';
    END IF;

    IF EXISTS (
        SELECT FROM wallets w
        LEFT JOIN (
            SELECT wallet_id, sum(CASE WHEN type = 'DEPOSIT' THEN amount ELSE -amount END) AS balance
            FROM wallet_transactions WHERE status = 'SUCCESSFUL' GROUP BY wallet_id
        ) t ON t.wallet_id = w.id
        WHERE w.balance IS DISTINCT FROM coalesce(t.balance, 0)
    ) THEN RAISE EXCEPTION 'Cash wallet balance differs from successful transactions'; END IF;

    IF EXISTS (
        SELECT FROM installments i
        LEFT JOIN (
            SELECT installment_id, sum(amount) AS paid FROM payments WHERE status = 'SUCCESSFUL' GROUP BY installment_id
        ) p ON p.installment_id = i.id
        WHERE i.paid_amount IS DISTINCT FROM coalesce(p.paid, 0)
    ) THEN RAISE EXCEPTION 'Installment paid amount differs from successful payments'; END IF;

    IF EXISTS (
        SELECT FROM payments p
        JOIN installments i ON i.id = p.installment_id
        JOIN credit_facilities f ON f.id = i.credit_facility_id
        JOIN wallets w ON w.user_id = f.user_id
        LEFT JOIN wallet_transactions t ON t.payment_id = p.id
        WHERE (p.method = 'WALLET' AND p.status = 'SUCCESSFUL'
               AND (t.id IS NULL OR (t.wallet_id, t.amount, t.type, t.status, t.reference_id)
                    IS DISTINCT FROM (w.id, p.amount, 'DEBIT'::varchar, 'SUCCESSFUL'::varchar, p.reference_number)))
           OR ((p.method <> 'WALLET' OR p.status <> 'SUCCESSFUL') AND t.id IS NOT NULL)
    ) THEN RAISE EXCEPTION 'Wallet-based payment and debit do not reconcile'; END IF;

    IF EXISTS (
        SELECT FROM credit_facilities f
        LEFT JOIN (
            SELECT credit_facility_id, sum(amount) AS spent FROM purchases WHERE status = 'COMPLETED'
            GROUP BY credit_facility_id
        ) p ON p.credit_facility_id = f.id
        WHERE f.available_amount IS DISTINCT FROM f.allocated_amount - coalesce(p.spent, 0)
    ) THEN RAISE EXCEPTION 'Available credit differs from allocation minus completed purchases'; END IF;

    IF EXISTS (
        SELECT FROM credit_facilities f
        JOIN credit_applications a ON a.id = f.credit_application_id
        LEFT JOIN (
            SELECT credit_facility_id, count(*) AS installment_count, sum(amount) AS principal,
                   min(installment_number) AS first_number, max(installment_number) AS last_number,
                   min(due_date) AS first_due_date
            FROM installments GROUP BY credit_facility_id
        ) i ON i.credit_facility_id = f.id
        WHERE a.status <> 'APPROVED' OR f.activated_at < a.updated_at OR f.activated_at > CURRENT_TIMESTAMP
           OR f.allocated_amount <> a.requested_amount OR i.principal IS DISTINCT FROM f.allocated_amount
           OR i.installment_count IS DISTINCT FROM a.installment_count::bigint
           OR i.first_number <> 1 OR i.last_number <> a.installment_count OR i.first_due_date < f.activated_at::date
    ) THEN RAISE EXCEPTION 'Installment schedule differs from approved facility terms'; END IF;

    IF NOT EXISTS (
        SELECT w.user_id FROM wallets w
        JOIN credit_facilities f ON f.user_id = w.user_id
        JOIN installments i ON i.credit_facility_id = f.id
        GROUP BY w.user_id, w.balance
        HAVING sum(i.amount - i.paid_amount) > 0 AND w.balance >= sum(i.amount - i.paid_amount)
    ) THEN RAISE EXCEPTION 'No customer wallet can cover a positive total outstanding balance'; END IF;

    -- Representative records for detail, search, collection and next-installment routes.
    IF NOT EXISTS (
        SELECT FROM users u JOIN wallets w ON w.user_id = u.id
        JOIN credit_facilities f ON f.user_id = u.id AND f.id = 1
        JOIN financiers k ON k.id = f.financier_id AND k.code = 'SEF'
        JOIN installments i ON i.credit_facility_id = f.id AND i.id = 102
        JOIN payments p ON p.installment_id = i.id AND p.id = 1021
        JOIN payments failure ON failure.installment_id = i.id AND failure.id = 1022
        JOIN wallet_transactions t ON t.wallet_id = w.id AND t.payment_id = p.id
        JOIN purchases purchase ON purchase.credit_facility_id = f.id AND purchase.id = 11
        JOIN merchants m ON m.id = purchase.merchant_id AND m.code = 'M001'
        WHERE u.id = 1 AND u.username = 'customer01' AND u.national_id = 'SIM-0001' AND u.mobile = '+12025550101'
          AND f.available_amount = 0 AND i.due_date < CURRENT_DATE AND i.paid_amount = 50
          AND failure.status = 'FAILED' AND w.balance = 1000
    ) OR (SELECT i.id FROM installments i JOIN credit_facilities f ON f.id = i.credit_facility_id
          WHERE f.user_id = 1 AND i.due_date >= CURRENT_DATE AND i.paid_amount < i.amount
          ORDER BY i.due_date, i.id LIMIT 1) IS DISTINCT FROM 104::bigint
    THEN RAISE EXCEPTION 'Representative customer API scenario is incomplete'; END IF;

    IF (SELECT count(*) FROM credit_facilities WHERE user_id = 1) < 2
        OR (SELECT count(*) FROM installments WHERE credit_facility_id = 1
             AND due_date < CURRENT_DATE AND paid_amount < amount) < 2
        OR NOT EXISTS (SELECT FROM credit_applications WHERE id = 61 AND status = 'REJECTED')
        OR NOT EXISTS (SELECT FROM credit_applications WHERE id = 63 AND status = 'PENDING')
        OR NOT EXISTS (SELECT FROM credit_applications a WHERE a.status = 'APPROVED'
                       AND NOT EXISTS (SELECT FROM credit_facilities WHERE credit_application_id = a.id))
        OR NOT EXISTS (SELECT FROM users WHERE id = 6 AND status = 'SUSPENDED')
        OR EXISTS (SELECT FROM credit_applications WHERE user_id = 50)
        OR EXISTS (SELECT FROM credit_facilities WHERE user_id = 50)
        OR EXISTS (SELECT FROM wallet_transactions t JOIN wallets w ON w.id = t.wallet_id WHERE w.user_id = 50)
        OR (SELECT count(*) FROM wallets WHERE user_id IN (5, 50) AND balance = 0) <> 2
        OR (SELECT count(*) FROM credit_facilities WHERE user_id = 2 AND status = 'CLOSED') <> 2
        OR EXISTS (SELECT FROM installments i JOIN credit_facilities f ON f.id = i.credit_facility_id
                   WHERE f.user_id = 2 AND i.paid_amount < i.amount)
        OR (SELECT count(*) FROM credit_facilities WHERE user_id = 3 AND available_amount = allocated_amount) <> 2
        OR EXISTS (SELECT FROM purchases p JOIN credit_facilities f ON f.id = p.credit_facility_id WHERE f.user_id = 3)
        OR NOT EXISTS (SELECT FROM installments i JOIN credit_facilities f ON f.id = i.credit_facility_id
                       WHERE f.user_id = 3 AND i.paid_amount < i.amount)
        OR NOT EXISTS (SELECT FROM credit_facilities WHERE user_id = 4 AND available_amount > 0
                       AND available_amount < allocated_amount)
        OR NOT EXISTS (
            SELECT FROM wallets w
            JOIN credit_facilities f ON f.user_id = w.user_id
            JOIN installments i ON i.credit_facility_id = f.id
            WHERE w.user_id = 4
            GROUP BY w.id, w.balance
            HAVING w.balance = 250 AND sum(i.amount - i.paid_amount) FILTER (WHERE i.due_date < CURRENT_DATE) = 300
        )
        OR (SELECT count(*) FROM credit_facilities WHERE user_id = 5) <> 2
        OR EXISTS (SELECT FROM installments i JOIN credit_facilities f ON f.id = i.credit_facility_id
                   WHERE f.user_id = 5 AND i.due_date < CURRENT_DATE AND i.paid_amount < i.amount)
        OR (SELECT i.id FROM installments i JOIN credit_facilities f ON f.id = i.credit_facility_id
            WHERE f.user_id = 5 AND i.due_date >= CURRENT_DATE AND i.paid_amount < i.amount
            ORDER BY i.due_date, i.id LIMIT 1) IS DISTINCT FROM 502::bigint
        OR (SELECT count(DISTINCT t.status) FROM wallet_transactions t JOIN wallets w ON w.id = t.wallet_id
            WHERE w.user_id = 5 AND t.type = 'DEPOSIT' AND t.status IN ('FAILED', 'PENDING')) <> 2
        OR (SELECT count(DISTINCT financier_id) FROM credit_facilities) < 4
        OR NOT EXISTS (SELECT FROM financiers WHERE status = 'INACTIVE')
        OR NOT EXISTS (SELECT FROM merchants m WHERE status = 'INACTIVE'
                       AND NOT EXISTS (SELECT FROM purchases WHERE merchant_id = m.id))
        OR (SELECT count(DISTINCT category) FROM merchants) < 2
        OR (SELECT count(DISTINCT merchant_id) FROM purchases WHERE credit_facility_id = 1 AND status = 'COMPLETED') < 2
        OR (SELECT count(DISTINCT status) FROM purchases) <> 4
        OR (SELECT count(DISTINCT status) FROM payments) <> 3
        OR (SELECT count(DISTINCT status) FROM wallet_transactions WHERE type = 'DEPOSIT') <> 3
    THEN RAISE EXCEPTION 'Expected customer, provider, merchant or transaction coverage is incomplete'; END IF;
END $$;

COMMIT;
