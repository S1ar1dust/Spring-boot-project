# Spring-boot-project
Was a collorative spring boot class project

# Regulated Financial Ledger (CS 4760 Team 4)

A logged-in user can record a transfer between accounts and see the transaction ID once it is posted. Security and correctness are the product: role-based access, an immutable audit trail, and a zero-sum ledger invariant that is tested against a real database.

## Prerequisites
- Eclipse Temurin (Java) 25
- Docker Desktop
- Node.js 24 (for the frontend)
- Maven 3.9+ (or the included wrapper: `./mvnw`, or `.\mvnw.cmd` on Windows)

## Setup

Create your local environment file from the example (`.env` is not committed):

```
cp .env.example .env
```

On Windows PowerShell: `Copy-Item .env.example .env`

## Run the Database, Backend, and Frontend
```
docker compose up --build
```

Open **http://localhost:5173**

## Demo Login

| Role | Username | Password |
|------|----------|----------|
| Employee | `student` | `student` |
| Accountant | `accountant` | `accountant` |
| Admin | `admin` | `admin` |

These accounts are created only by the `dev` profile, which docker compose enables.

## Business Rules

### 1. Every financial transaction must balance to zero

Every financial transaction must contain ledger entries whose amounts sum to zero. Money leaving one account must be matched by an equal amount entering another account. An unbalanced transaction is rejected before its ledger entries are saved.

- **Aggregate root:** `LedgerTransaction`
- **Enforcing method:** `LedgerTransaction.addBalancedEntries()`
- **Service method:** `LedgerService.postTransfer()`
- **Test:** `LedgerInvariantIT.unbalancedEntriesAreRejected()`
- **Database constraints:** `ledger_line.amount_cents` is NOT NULL, and `ledger_line.txn_id` references `ledger_transaction.id` through a foreign key.
- **Database limitation:** A standard row-level CHECK constraint cannot enforce a sum across multiple ledger rows. The zero-sum invariant is currently enforced by the aggregate method.

### 2. Only administrators may change employee roles, and every change is logged

Only a user with the `Admin` role may change another employee's role. Every successful change is recorded in an audit log. An unauthorized request is rejected before any role is changed.

- **Security config:** `SecurityConfig.filterChain()` requires the `ADMIN` role for every `/api/admin/**` request
- **Enforcing method:** `AdminUserController.changeRole()`, guarded by a class-level `@PreAuthorize("hasRole('ADMIN')")`
- **Service method:** `UserRoleService.changeRole()`
- **Test:** None yet. Needed: `student` and `accountant` get 403, and `admin` succeeds and one `audit_log` row is written.
- **Database constraints:** `Users.role_id` references `Roles.role_id` through a foreign key, and `audit_log.actor_user_id` and `audit_log.target_user_id` reference `users.user_id` through foreign keys.
- **Database limitation:** The database does not know who is an admin, and `audit_log` has no append-only trigger. The rule is enforced by the application layers.

### 3. Every ledger change must have an audit row, and audit rows are immutable

Posting or editing a transaction writes an audit row (who, which action, which table) in the same database transaction as the ledger change. If the audit row cannot be written, the whole change is rolled back. Audit rows cannot be updated or deleted.

- **Security config:** `@EnableMethodSecurity` is on in `SecurityConfig`; ledger writes require a signed-in `ADMIN` or `ACCOUNTANT`
- **Enforcing method:** `LedgerService.postTransfer()` and `LedgerService.updateTransaction()`, both `@PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")` and `@Transactional`
- **Service method:** the private `LedgerService.saveAuditLog()`, called inside the same transaction
- **Test:** `LedgerAuditIT` (see "Seam: Audit Trail" below)
- **Database constraints:** `Audit_Logs.user_id` and `action_id` are foreign keys, and the `Audit_Guard` trigger raises an error on any `UPDATE` or `DELETE` of `Audit_Logs`
- **Database limitation:** The trigger does not stop `TRUNCATE` or a database superuser who disables it. The hash chain stored in each row is written but not verified by the application.

## Seam: Audit Trail

The seam is the boundary between the ledger write path and the audit store. A ledger change without an audit row is impossible: both are written in one transaction, so if the audit write fails the ledger change is rolled back. See `docs/seam_map.md` and `docs/adr/0002-audit-trail-seam.md`.

### Where it lives

- **Audit writer:** `LedgerService.java`, `AuditLogs.java`, `AuditLogsRepository.java`
- **Role-change audit writer:** `UserRoleService.java`
- **Audit table and immutability trigger:** `app/src/main/resources/db/migration/V1__init.sql`
- **Integration test:** `app/src/test/java/edu/wsu/capstone/app/ledger/LedgerAuditIT.java`

### How to see it

1. Start the stack: `docker compose up --build`
2. Log in at http://localhost:5173 as `accountant` / `accountant` and post a transfer.
3. Open a database shell:

   ```
   docker compose exec db psql -U demo -d appdb
   ```

4. Look at the newest audit rows. You should see a new row for the transfer you just posted:

   ```sql
   SELECT log_num, user_id, action_id, target_table_name, before_change, after_change, created_at
   FROM Audit_Logs ORDER BY log_num DESC LIMIT 5;
   ```

5. Try to tamper with it. The database rejects the change with `UPDATE and DELETE actions are forbidden on this table.`:

   ```sql
   UPDATE Audit_Logs SET after_change = 'tampered' WHERE log_num = 1;
   ```

6. To see the failure case verified automatically, run `LedgerAuditIT` (Testing, section 3). One of its tests posts a transfer as a user who has no row in `Users`; the audit write fails and the ledger rows are rolled back.

## Testing

Run the following commands from the repository root directory. Docker Desktop must be running for the integration tests.

### 1. Password Encoder Unit Test

```
mvn -pl app -Dtest=PasswordEncoderTest test
```

This test checks that passwords are handled using the configured password-encoding mechanism rather than stored as plain text.

### 2. Authentication Integration Test

```
mvn -pl app -Dit.test=AuthIT verify
```

This command runs the `AuthIT` integration test through Maven Failsafe. It verifies login, logout, CSRF handling, and rejection of unauthenticated requests.

### 3. Ledger Audit Integration Test (seam test)

```
mvn -B clean verify -pl app -am -Dit.test=LedgerAuditIT
```

This command runs the `LedgerAuditIT` integration test through Maven Failsafe, using Testcontainers to start a real PostgreSQL database. It verifies the ledger audit trail:

- A posted transfer writes an audit row for the acting user.
- An invalid transfer is rejected and writes no ledger or audit rows.
- A ledger change is rolled back if its audit row cannot be written.
- Audit rows cannot be updated or deleted.

On Windows PowerShell, put quotes around the `-D` argument:

```
mvn -B clean verify -pl app -am "-Dit.test=LedgerAuditIT"
```

### 4. Run All Tests

```
mvn verify
```

This is the recommended command to run before submitting changes. It runs the unit tests (Surefire) and all integration tests (Failsafe).

### 5. Verify the Results

- Confirm that Maven finishes with `BUILD SUCCESS`.
- Confirm that `PasswordEncoderTest` passes.
- Confirm that Failsafe ran `LedgerAuditIT` (`Tests run: 4, Failures: 0, Errors: 0`), `LedgerInvariantIT`, and `AuthIT`.
- In CI, open the "Build and test" step and search the log for `LedgerAuditIT` to confirm it ran.
- Confirm that the CI pipeline passes on the commit being submitted.

## Architecture Decisions

- [ADR-0001: Balanced double-entry transfers](docs/adr/0001-double-entry-ledger.md)
- [ADR-0002: Audit trail seam and its failure case](docs/adr/0002-audit-trail-seam.md)
- [Seam map](docs/seam_map.md)

## Layout
```
cs4760-team4-regulated/
├── pom.xml                    # parent (aggregator) POM — Java 25, Spring Boot 4.1
├── docker-compose.yml         # PostgreSQL 17, backend, frontend
├── .env.example               # copy to .env (not committed)
├── common/                    # shared error model (ApiException)
├── app/                       # the Spring Boot service
│   └── src/main/java/edu/wsu/capstone/app/
│       ├── config/            # SecurityConfig, exception handling
│       ├── auth/              # login / session endpoints
│       ├── ledger/            # LedgerService, LedgerTransaction, repositories
│       ├── audit_stream/      # Audit_Logs entity and repository
│       ├── action/            # audit action types
│       ├── admin/             # role management (UserRoleService)
│       └── user/              # users and dev seeding
│   └── src/main/resources/db/migration/   # Flyway SQL (V1–V4)
│   └── src/test/java/...      # PasswordEncoderTest, AuthIT, LedgerInvariantIT, LedgerAuditIT
├── frontend/                  # React 19 + Vite
└── docs/                      # seam map and ADRs
```
