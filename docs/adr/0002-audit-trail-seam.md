ADR-0002: Write the Audit Row in the Same Database Transaction as the Ledger Change
- Status: Accepted
- Date: 2026-11-29
- Decision owners: Team 4
- Scope: Audit trail seam (Seam D) — ledger writes and the Audit_Logs table

Context
The ledger is a regulated financial record. Every change to it must be traceable to a user and an action, and the trace must not be alterable afterward. The seam is the boundary between the ledger write path (LedgerService) and the audit store (Audit_Logs, written through AuditLogsRepository).

Two things can go wrong at this seam:
1. A ledger change is committed but no audit row exists for it (an untraceable change).
2. An audit row exists, or is later edited or removed, so the record no longer reflects what happened.

An earlier version of the service tried to handle failure inside the write path by writing an extra "failed upload" audit row after saving each ledger line. That method (LedgerService.post()) was never called by the controller, did not remove or undo anything, and wrote a misleading audit row for every line it processed. It has been deleted.

Decision
1. Atomic write. postTransfer() and updateTransaction() are @Transactional. They save the ledger rows and then call saveAuditLog() inside the same transaction. The audit row records the acting user (from the Spring Security context), the "Transaction" action, the target table, and a description such as POST_TRANSACTION with the transaction id.
2. Failure case: no audit row means no ledger change. If the audit write cannot happen (for example the authenticated user has no row in Users, or the database rejects the insert), the service throws a runtime exception. Spring rolls back the whole transaction, so the ledger rows are not committed either. We do not write compensating "failure" audit rows, because a rolled-back transaction leaves nothing to explain.
3. Immutable audit table. Audit_Logs has a BEFORE UPDATE OR DELETE row trigger (Immutablity_Guard, which calls the function Audit_Guard()) that always raises an exception. Audit rows can be inserted but not changed or removed through normal SQL.
4. Hash chain. Each row stores validation_hash and previous_hash. previous_hash is the validation_hash of the preceding row (the first row uses a random seed), and validation_hash is an Argon2 hash of previous_hash. This links the rows in order, so a removed or reordered row could in principle be detected.
5. Rejected requests write nothing. Business-rule failures (blank memo, same account, non-positive amount, unknown account) are thrown before any write, so they create neither ledger rows nor audit rows.

Alternatives considered
1. Write audit rows from a separate transaction or an asynchronous event. Rejected because the audit write could fail or be lost independently of the ledger change, which recreates problem 1.
2. Write a "failed" audit row when a ledger write fails. Rejected. It required catching errors inside the transaction (which would roll the failure row back as well, or require a second transaction), and the old implementation produced misleading rows on every line.
3. Database triggers that write the audit row automatically. Not selected. A trigger cannot easily know the application user and the business action. It would be a reasonable later hardening.
4. Application-level check only for immutability. Rejected because application code can be bypassed; the trigger enforces it in the database.

Consequences
Positive
- A committed ledger change always has a matching audit row, and a failed audit write leaves the ledger unchanged.
- Audit rows cannot be edited or deleted with UPDATE or DELETE.
- The behavior is verified against real PostgreSQL by LedgerAuditIT.

Trade-offs and limitations
- The audit write adds work to every ledger write and makes ledger writes depend on the audit table being available.
- The immutability trigger does not block TRUNCATE, and a database superuser or the table owner can disable the trigger. Production hardening would use restricted database roles and revoke TRUNCATE.
- The hash chain is written but not verified by any code in this project. The hash is computed from the previous hash only, not from the row's own contents (user, action, before_change, after_change), so it would not reveal an edit to those columns. The last row is read without locking, so two concurrent writes could both chain to the same previous row.
- The guarantee is enforced by the application. A direct SQL write to the ledger tables bypasses the audit step, because no database trigger writes audit rows.
- before_change and after_change are VARCHAR(255). A very long memo can make the audit insert fail, which rolls back the transfer.
- before_change and after_change currently hold an action label and a short description, not a full before/after snapshot of the changed data.
- Role changes (UserRoleService.changeRole) are logged to a separate audit_log table that does not have the immutability trigger.

Implementation evidence
- app/src/main/java/edu/wsu/capstone/app/ledger/LedgerService.java — postTransfer(), updateTransaction() and the private saveAuditLog() method.
- app/src/main/java/edu/wsu/capstone/app/audit_stream/AuditLogs.java and AuditLogsRepository.java — the audit entity and repository.
- app/src/main/resources/db/migration/V1__init.sql — Audit_Logs table, the Immutablity_Guard trigger, and the Audit_Guard() function.
- app/src/test/java/edu/wsu/capstone/app/ledger/LedgerAuditIT.java — integration test using Testcontainers.

Verification
LedgerAuditIT starts PostgreSQL with Testcontainers, runs the Flyway migrations, and checks that: a posted transfer writes one audit row for the acting user; an invalid transfer writes no ledger or audit rows; a ledger change is rolled back when the audit row cannot be written (an authenticated user missing from Users); and UPDATE and DELETE on Audit_Logs are rejected. Run it with mvn -B clean verify -pl app -am -Dit.test=LedgerAuditIT.