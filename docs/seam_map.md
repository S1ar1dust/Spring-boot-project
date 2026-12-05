# Seam Map

Paths are relative to the repo root.

## Seam A: Request propagation

- **Calling client:** `frontend/src/api/client.ts`
- **Context propagation:** `app/src/main/java/edu/wsu/capstone/app/config/SecurityConfig.java`
- **Receiving controller:** `app/src/main/java/edu/wsu/capstone/app/ledger/LedgerController.java`

## Seam D: Audit trail

- **Audit writer:** `app/src/main/java/edu/wsu/capstone/app/ledger/LedgerService.java`, `app/src/main/java/edu/wsu/capstone/app/audit_stream/AuditLogs.java`, `app/src/main/java/edu/wsu/capstone/app/audit_stream/AuditLogsRepository.java`
- **Role-change audit writer:** `app/src/main/java/edu/wsu/capstone/app/admin/UserRoleService.java`
- **Audit table migration:** `app/src/main/resources/db/migration/V1__init.sql`, `app/src/main/resources/db/migration/V2__role_change_trail.sql`

## Seam IT test

The integration test that exercises Seam D (audit trail) against real PostgreSQL using Testcontainers, run by Failsafe:

- `app/src/test/java/edu/wsu/capstone/app/ledger/LedgerAuditIT.java`
