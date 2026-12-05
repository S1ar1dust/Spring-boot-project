ALTER TABLE ledger_line
ADD COLUMN account_id integer REFERENCES accounts(account_id);

CREATE INDEX idx_line_account
ON ledger_line(account_id);