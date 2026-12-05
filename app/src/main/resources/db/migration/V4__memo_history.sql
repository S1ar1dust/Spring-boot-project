CREATE TABLE transaction_memo_history (
    id UUID PRIMARY KEY,
    transaction_id UUID NOT NULL REFERENCES ledger_transaction(id),
    user_id INT NOT NULL REFERENCES users(user_id),

    old_memo TEXT NOT NULL,
    new_memo TEXT NOT NULL,

    old_from_account_id INT,
    new_from_account_id INT,

    old_to_account_id INT,
    new_to_account_id INT,

    old_amount_cents BIGINT,
    new_amount_cents BIGINT,

    changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_memo_history_transaction
    ON transaction_memo_history(transaction_id);

CREATE OR REPLACE FUNCTION prevent_memo_history_changes()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Memo history is append-only. Updates and deletes are prohibited.';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER transaction_memo_history_append_only
BEFORE UPDATE OR DELETE ON transaction_memo_history
FOR EACH ROW
EXECUTE FUNCTION prevent_memo_history_changes();