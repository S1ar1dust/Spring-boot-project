
-- Remove the old balance trigger from Entries
DROP TRIGGER IF EXISTS trg_txn_balanced ON Entries;

-- Create the balance validation function for ledger_line
CREATE OR REPLACE FUNCTION assert_ledger_txn_balanced()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    checked_transaction_id UUID;
    transaction_total NUMERIC;
BEGIN
    -- Check the old transaction when updating or deleting
    IF TG_OP IN ('UPDATE', 'DELETE') THEN
        checked_transaction_id := OLD.txn_id;

        SELECT COALESCE(SUM(amount_cents), 0)
        INTO transaction_total
        FROM ledger_line
        WHERE txn_id = checked_transaction_id;

        IF transaction_total <> 0 THEN
            RAISE EXCEPTION
                'Transaction % is not balanced',
                checked_transaction_id;
        END IF;
    END IF;

    -- Check the new transaction when inserting or updating
    IF TG_OP IN ('INSERT', 'UPDATE') THEN
        checked_transaction_id := NEW.txn_id;

        SELECT COALESCE(SUM(amount_cents), 0)
        INTO transaction_total
        FROM ledger_line
        WHERE txn_id = checked_transaction_id;

        IF transaction_total <> 0 THEN
            RAISE EXCEPTION
                'Transaction % is not balanced',
                checked_transaction_id;
        END IF;
    END IF;

    RETURN NULL;
END;
$$;

-- Attach the deferred balance trigger to the actual ledger table
CREATE CONSTRAINT TRIGGER trg_ledger_txn_balanced
AFTER INSERT OR UPDATE OR DELETE ON ledger_line
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE FUNCTION assert_ledger_txn_balanced();
