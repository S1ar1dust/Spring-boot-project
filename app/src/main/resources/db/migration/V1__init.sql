-- ============================================================
-- DATABASE TABLES
-- ============================================================

CREATE TABLE Legal_Entity (
    entity_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    object_name VARCHAR(100) NOT NULL,
    description TEXT NOT NULL
);

CREATE TABLE Account_Types (
    account_type_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(20) NOT NULL,
    description VARCHAR(200) NOT NULL
);

CREATE TABLE Accounts (
    account_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    account_type_id INT REFERENCES Account_Types(account_type_id) NOT NULL,
    entity_id INT REFERENCES Legal_Entity(entity_id) NOT NULL,
    name VARCHAR(20) NOT NULL
);

CREATE TABLE Roles (
    role_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE Users (
    user_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    account_id INT REFERENCES Accounts(account_id) UNIQUE NOT NULL,
    role_id INT REFERENCES Roles(role_id),
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    username VARCHAR(40) NOT NULL UNIQUE,
    password VARCHAR NOT NULL,
    email VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE Relationships (
    relationship_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    relationship_name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE Actions (
    action_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    action_name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE User_Relationships (
    user_id INT NOT NULL REFERENCES Users(user_id),
    relationship_id INT NOT NULL REFERENCES Relationships(relationship_id),
    entity_id INT NOT NULL REFERENCES Legal_Entity(entity_id),
    PRIMARY KEY (user_id, relationship_id, entity_id)
);

CREATE TABLE Transactions (
    transaction_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    entity_id INT REFERENCES Legal_Entity(entity_id) NOT NULL,
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE Entries (
    entry_id INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    user_id INT REFERENCES Users(user_id) NOT NULL,
    transaction_id INT REFERENCES Transactions(transaction_id) NOT NULL,
    amount NUMERIC NOT NULL
);

CREATE TABLE Audit_Logs (
    log_num INT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    user_id INT REFERENCES Users(user_id) NOT NULL,
    action_id INT REFERENCES Actions(action_id) NOT NULL,
    target_table_name VARCHAR(50) NOT NULL,
    before_change VARCHAR(255) NOT NULL,
    after_change VARCHAR(255) NOT NULL,
    validation_hash VARCHAR(130) NOT NULL,
    previous_hash VARCHAR(130) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);


-- ============================================================
-- ORIGINAL LEDGER TABLES
-- ============================================================

CREATE TABLE ledger_transaction (
    id UUID PRIMARY KEY,
    memo TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE ledger_line (
    id UUID PRIMARY KEY,
    txn_id UUID NOT NULL REFERENCES ledger_transaction(id),
    account TEXT NOT NULL,
    amount_cents BIGINT NOT NULL
);

CREATE INDEX idx_line_txn ON ledger_line(txn_id);

CREATE TABLE audit_log (
    id UUID PRIMARY KEY,
    action TEXT NOT NULL,
    detail TEXT NOT NULL,
    at TIMESTAMPTZ NOT NULL DEFAULT now()
);


-- ============================================================
-- USER IDENTITY FOR RLS
-- Spring Boot sets app.user_id per transaction.
-- ============================================================

CREATE OR REPLACE FUNCTION user_id()
RETURNS INT
LANGUAGE SQL
STABLE
AS $$
    SELECT NULLIF(
        current_setting('app.user_id', true),
        ''
    )::INT;
$$;


-- ============================================================
-- RLS PERMISSION FUNCTIONS
-- SECURITY DEFINER functions must be owned by a trusted
-- database role with access to the underlying tables.
-- ============================================================

CREATE OR REPLACE FUNCTION has_relationship(
    required_name TEXT,
    target_entity_id INT
)
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
SET row_security = off
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM User_Relationships ur
        JOIN Relationships r
            ON r.relationship_id = ur.relationship_id
        WHERE ur.user_id = user_id()
          AND ur.entity_id = target_entity_id
          AND r.relationship_name = required_name
    );
$$;


CREATE OR REPLACE FUNCTION has_user_relationship(
    required_name TEXT,
    target_user_id INT
)
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
SET row_security = off
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM Users u
        JOIN Accounts a
            ON a.account_id = u.account_id
        JOIN User_Relationships ur
            ON ur.user_id = user_id()
        JOIN Relationships r
            ON r.relationship_id = ur.relationship_id
        WHERE u.user_id = target_user_id
          AND ur.entity_id = a.entity_id
          AND r.relationship_name = required_name
    );
$$;


CREATE OR REPLACE FUNCTION current_user_entity_id()
RETURNS INT
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
SET row_security = off
AS $$
    SELECT a.entity_id
    FROM Users u
    JOIN Accounts a ON a.account_id = u.account_id
    WHERE u.user_id = user_id();
$$;


CREATE OR REPLACE FUNCTION entry_entity_id(target_transaction_id INT)
RETURNS INT
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public, pg_temp
SET row_security = off
AS $$
    SELECT entity_id
    FROM Transactions
    WHERE transaction_id = target_transaction_id;
$$;


-- ============================================================
-- TRANSACTION BALANCE VALIDATION
-- ============================================================

CREATE OR REPLACE FUNCTION assert_txn_balanced()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    checked_transaction_id INT;
    transaction_total NUMERIC;
BEGIN
    IF TG_OP <> 'INSERT' THEN
        checked_transaction_id := OLD.transaction_id;

        SELECT COALESCE(SUM(amount), 0)
        INTO transaction_total
        FROM Entries
        WHERE transaction_id = checked_transaction_id;

        IF transaction_total <> 0 THEN
            RAISE EXCEPTION
                'Transaction % is not balanced',
                checked_transaction_id;
        END IF;
    END IF;

    IF TG_OP <> 'DELETE' THEN
        checked_transaction_id := NEW.transaction_id;

        SELECT COALESCE(SUM(amount), 0)
        INTO transaction_total
        FROM Entries
        WHERE transaction_id = checked_transaction_id;

        IF transaction_total <> 0 THEN
            RAISE EXCEPTION
                'Transaction % is not balanced',
                checked_transaction_id;
        END IF;
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_txn_balanced
AFTER INSERT OR UPDATE OR DELETE ON Entries
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE FUNCTION assert_txn_balanced();


-- ============================================================
-- PERMISSION TRIGGERS
-- ============================================================

CREATE OR REPLACE FUNCTION user_permissions_check()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    target_entity INT;
BEGIN
    CASE TG_TABLE_NAME
        WHEN 'entries' THEN
            target_entity := entry_entity_id(
                CASE WHEN TG_OP = 'DELETE'
                    THEN OLD.transaction_id
                    ELSE NEW.transaction_id
                END
            );

        WHEN 'transactions' THEN
            target_entity := CASE WHEN TG_OP = 'DELETE'
                THEN OLD.entity_id
                ELSE NEW.entity_id
            END;

        WHEN 'accounts' THEN
            target_entity := CASE WHEN TG_OP = 'DELETE'
                THEN OLD.entity_id
                ELSE NEW.entity_id
            END;
    END CASE;

    IF NOT has_relationship(TG_ARGV[0], target_entity) THEN
        RAISE EXCEPTION
            'Permission denied for %',
            TG_TABLE_NAME
            USING ERRCODE = '42501';
    END IF;

    RETURN OLD;
END;
$$;

CREATE TRIGGER trg_entries_permissions_check
BEFORE UPDATE OR DELETE ON Entries
FOR EACH ROW
EXECUTE FUNCTION user_permissions_check('Entries');

CREATE TRIGGER trg_transactions_permissions_check
BEFORE UPDATE OR DELETE ON Transactions
FOR EACH ROW
EXECUTE FUNCTION user_permissions_check('Transactions');

CREATE TRIGGER trg_accounts_permissions_check
BEFORE UPDATE OR DELETE ON Accounts
FOR EACH ROW
EXECUTE FUNCTION user_permissions_check('Accounts');


-- ============================================================
-- AUDIT LOG IMMUTABILITY
-- ============================================================

CREATE OR REPLACE FUNCTION Audit_Guard()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION
        'UPDATE and DELETE actions are forbidden on this table.';
END;
$$;

CREATE TRIGGER Immutablity_Guard
BEFORE UPDATE OR DELETE ON Audit_Logs
FOR EACH ROW
EXECUTE FUNCTION Audit_Guard();


-- ============================================================
-- ENABLE ROW LEVEL SECURITY
-- ============================================================

ALTER TABLE Entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE Transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE Users ENABLE ROW LEVEL SECURITY;
ALTER TABLE Accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE User_Relationships ENABLE ROW LEVEL SECURITY;
ALTER TABLE Relationships ENABLE ROW LEVEL SECURITY;
ALTER TABLE Audit_Logs ENABLE ROW LEVEL SECURITY;


-- ============================================================
-- ENTRIES POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Entries
FOR SELECT
USING (
    has_relationship(
        'Entries',
        entry_entity_id(transaction_id)
    )
);


-- ============================================================
-- TRANSACTIONS POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Transactions
FOR SELECT
USING (
    has_relationship('Transactions', entity_id)
);


-- ============================================================
-- USERS POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Users
FOR SELECT
USING (
    has_user_relationship('Users', user_id)
);

CREATE POLICY users_update_policy ON Users
FOR UPDATE
USING (
    has_user_relationship('Users', user_id)
)
WITH CHECK (
    has_user_relationship('Users', user_id)
);


-- ============================================================
-- ACCOUNTS POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Accounts
FOR SELECT
USING (
    has_relationship('Accounts', entity_id)
);


-- ============================================================
-- USER RELATIONSHIPS POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON User_Relationships
FOR SELECT
USING (
    has_relationship('User_Relationships', entity_id)
);


-- ============================================================
-- RELATIONSHIPS POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Relationships
FOR SELECT
USING (
    has_relationship(
        'Relationships',
        current_user_entity_id()
    )
);


-- ============================================================
-- AUDIT LOG POLICIES
-- ============================================================

CREATE POLICY user_read_policy ON Audit_Logs
FOR SELECT
USING (
    has_relationship(
        'Audit_Logs',
        current_user_entity_id()
    )
);


-- ============================================================
-- SEED DATA
-- ============================================================

INSERT INTO Legal_Entity (
    entity_id, object_name, description
)
OVERRIDING SYSTEM VALUE
VALUES (
    1, 'Fake Company', 'A fake test company'
);

INSERT INTO Account_Types (
    account_type_id, name, description
)
OVERRIDING SYSTEM VALUE
VALUES (
    1, 'Checking',
    'Performs checking transactions for business'
);

INSERT INTO Accounts (
    account_id, account_type_id, entity_id, name
)
OVERRIDING SYSTEM VALUE
VALUES
    (1, 1, 1, 'Test Checking'),
    (2, 1, 1, 'Student Checking'),
    (3, 1, 1, 'Accountant Checking'),
    (4, 1, 1, 'Admin Checking');


INSERT INTO Roles (name)
VALUES
    ('Employee'),
    ('Accountant'),
    ('Admin');

ALTER TABLE Users
ALTER COLUMN role_id SET DEFAULT 1;


INSERT INTO Users (
    user_id,
    account_id,
    role_id,
    first_name,
    last_name,
    username,
    password,
    email
)
OVERRIDING SYSTEM VALUE
VALUES (
    1,
    1,
    (SELECT role_id FROM Roles WHERE name = 'Accountant'),
    'demoFirst',
    'demoLast',
    'demo',
    '$argon2id$v=19$m=65536,t=3,p=2$M+pJawPLC/P0KG5N9ZPEFQ$fah9Guv0f3NSf6OT/9S3b6gguErxcK+tOa7kX1izW8lP8III5/2AyK/SspYukcCNSh0l0OOsIEHqzs4bprK/VYV3Ov86CZ5T56QcpQJJWj/kMSoeUrM3LQhId0JoR2V4qNTbHMZpoEYWoyqwLGBtp70CxV0VbgRqHxDfmRJLEeEaLf91UVCkr0WTp5DJuBBM0Gw7ox1H+DgXn+CDbiBsBkKMd1WYsUmhIic6yK1yjwIyloYl9403kW/QQ7y6lrO/B5Io+GcQ2A0dE53AsL2itj9sP+tFYX1dZ+j7vXSeMHWjp41V94yAqI1y/7LkEhAO3MEaGfzYh+n83RwwVFZ6',
    'demo@gmail.com'
);


INSERT INTO Actions (
    action_id, action_name, description
)
OVERRIDING SYSTEM VALUE
VALUES
    (1, 'TEST', 'TEST ACTION'),
    (2, 'Auditing', 'Audits data in current system for company'),
    (3, 'Transaction', 'Add transaction data in current system for company');


-- ============================================================
-- SYNCHRONIZE IDENTITY SEQUENCES
-- ============================================================

SELECT setval(
    pg_get_serial_sequence('users', 'user_id'),
    (SELECT MAX(user_id) FROM Users)
);

SELECT setval(
    pg_get_serial_sequence('accounts', 'account_id'),
    (SELECT MAX(account_id) FROM Accounts)
);

SELECT setval(
    pg_get_serial_sequence('legal_entity', 'entity_id'),
    (SELECT MAX(entity_id) FROM Legal_Entity)
);

SELECT setval(
    pg_get_serial_sequence('account_types', 'account_type_id'),
    (SELECT MAX(account_type_id) FROM Account_Types)
);

SELECT setval(
    pg_get_serial_sequence('actions', 'action_id'),
    (SELECT MAX(action_id) FROM Actions)
);