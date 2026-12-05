ADR-0001: Represent Account Transfers as Balanced Double-Entry Transactions
- Status: Accepted
- Date: 2026-11-25
- Decision owners: Tyson Jaszkowiak
- Scope: Financial Ledger Service — account-to-account transfer creation
Context
The regulated financial ledger must preserve the accounting invariant that every posted transfer has equal and opposite entries. A transfer must not create or destroy value: the sum of its signed ledger entries must be zero. The system also needs to reject malformed transfers before they are persisted, including transfers with a missing memo, missing or identical accounts, a non-positive amount, or accounts that do not exist.

The current implementation exposes transfer creation through POST /api/transactions. The controller delegates to LedgerService.postTransfer(), which runs within a Spring transaction and creates a debit and a credit for the selected accounts.
Decision
We represent each account-to-account transfer as one LedgerTransaction with two LedgerLine entries:
- one outgoing entry with a negative amount for the source account;
- one incoming entry with an equal positive amount for the destination account.
The aggregate root, LedgerTransaction, owns the balance invariant through addBalancedEntries(). It rejects null entries and rejects a pair whose signed amounts do not sum to zero. LedgerService.postTransfer() validates the transfer request, loads both accounts, constructs the equal-and-opposite entries, and persists the transaction and its lines inside one @Transactional service operation. The service then records the corresponding audit event before returning.

A transfer is therefore accepted only when its required fields and account references are valid and its two ledger entries balance to zero.
Alternatives considered
1. Store a single signed amount on a transaction. Rejected because it does not explicitly represent both sides of the transfer and makes the double-entry invariant less visible.
2. Allow the controller or frontend to construct arbitrary ledger lines. Rejected because callers could submit inconsistent entries and would place an accounting rule outside the domain model.
3. Validate the balance only in the service method. Rejected because the aggregate root should protect its own invariant regardless of which caller constructs the transaction.
4. Use database constraints alone to enforce the sum of entries. Not selected for this implementation. The current schema has non-null and foreign-key constraints for ledger records, but it does not contain a database constraint that verifies the sum of all lines for a transaction. The balance rule is enforced by the aggregate method and exercised by integration tests.
Consequences
Positive
- Every transfer created through the transfer workflow has an explicit debit and credit.
- The aggregate root prevents an unbalanced pair from being added to a transaction.
- The service rejects invalid transfer inputs with application errors rather than persisting an invalid transfer.
- @Transactional keeps transaction creation, ledger-line persistence, and the audit write within one service transaction; a runtime failure causes the operation to roll back.
- The rule is testable independently at the aggregate level and through the PostgreSQL-backed service integration test.
Trade-offs and limitations
- The cross-entry sum is not currently enforced by a PostgreSQL CHECK constraint. The database migration defines the ledger tables and their required columns and relationships, while the aggregate method enforces the balancing rule.
- The current aggregate method accepts two entries, matching the account-to-account transfer workflow. More complex multi-line journal entries would require extending the aggregate API and its validation.
- The decision covers transfer creation. It does not claim that every legacy ledger-writing path or every possible direct database write is protected by the same aggregate method.
Implementation evidence
The following code in the supplied project implements this decision:
- app/src/main/java/edu/wsu/capstone/app/ledger/LedgerTransaction.java — addBalancedEntries() rejects null entries and requires the two signed amounts to sum to zero.
- app/src/main/java/edu/wsu/capstone/app/ledger/LedgerService.java — postTransfer() validates memo, account IDs, distinct accounts, positive amount, and account existence; constructs equal-and-opposite entries; persists the transaction and lines; and writes the audit record within the @Transactional method.
- app/src/main/java/edu/wsu/capstone/app/ledger/LedgerController.java — POST /api/transactions delegates transfer creation to the service using a validated request DTO.
- app/src/main/resources/db/migration/V1__init.sql — defines the ledger transaction and ledger line tables, including required columns and the line-to-transaction foreign key. It does not currently enforce the cross-row balancing sum.
- app/src/test/java/edu/wsu/capstone/app/ledger/LedgerInvariantIT.java — uses a PostgreSQL Testcontainers database and verifies that a same-account transfer is rejected without changing the ledger net, a valid transfer posts while keeping the ledger net at zero, and an unbalanced pair is rejected by the aggregate.
Verification
The repository's LedgerInvariantIT provides integration coverage for the accepted behavior against PostgreSQL using Testcontainers. The aggregate-level test verifies rejection of unbalanced entries, and the service-level tests verify rejection of an invalid same-account transfer and successful posting of a balanced transfer.
