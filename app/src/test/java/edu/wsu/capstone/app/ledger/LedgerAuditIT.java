package edu.wsu.capstone.app.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import edu.wsu.capstone.common.ApiException;

/**
 * Seam D (audit trail) against a real PostgreSQL started by Testcontainers.
 * Flyway runs V1..V4 on the container, so the Audit_Logs table, its
 * immutability trigger and the seeded users/accounts/actions are all real.
 *
 * Because of the "IT" suffix this class is run by Failsafe during
 * `mvn verify` (not by Surefire).
 */
@SpringBootTest
@Testcontainers
@WithMockUser(username = "demo", roles = "ACCOUNTANT")
class LedgerAuditIT {

    private static final int TRANSACTION_ACTION_ID = 3; // seeded in V1
    private static final int DEMO_USER_ID = 1;           // seeded in V1

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:17");

    @Autowired
    LedgerService service;

    @Autowired
    JdbcTemplate jdbc;

    // ------------------------------------------------------------------
    // A ledger change always leaves an audit row
    // ------------------------------------------------------------------
    @Test
    void postedTransferWritesAnAuditRowForTheActingUser() {
        long auditBefore = count("Audit_Logs");

        LedgerTransaction txn = service.postTransfer("audited transfer", 1, 2, 500);

        assertThat(count("Audit_Logs")).isEqualTo(auditBefore + 1);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT * FROM Audit_Logs ORDER BY log_num DESC LIMIT 1");

        assertThat(row.get("user_id")).isEqualTo(DEMO_USER_ID);
        assertThat(row.get("action_id")).isEqualTo(TRANSACTION_ACTION_ID);
        assertThat(row.get("target_table_name")).isEqualTo("LedgerLine");
        assertThat(row.get("before_change")).isEqualTo("POST_TRANSACTION");
        assertThat((String) row.get("after_change"))
                .contains("txn=" + txn.getId());
        assertThat((String) row.get("validation_hash")).isNotBlank();
        assertThat((String) row.get("previous_hash")).isNotBlank();
    }

    // ------------------------------------------------------------------
    // Business rule rejects an invalid action and nothing is written
    // ------------------------------------------------------------------
    @Test
    void rejectedTransferWritesNoLedgerRowsAndNoAuditRow() {
        long auditBefore = count("Audit_Logs");
        long txnBefore = count("ledger_transaction");
        long linesBefore = count("ledger_line");

        assertThatThrownBy(() -> service.postTransfer("bad", 1, 1, 500))
                .isInstanceOf(ApiException.class);

        assertThat(count("Audit_Logs")).isEqualTo(auditBefore);
        assertThat(count("ledger_transaction")).isEqualTo(txnBefore);
        assertThat(count("ledger_line")).isEqualTo(linesBefore);
    }

    // ------------------------------------------------------------------
    // A ledger change WITHOUT an audit row is impossible: if the audit
    // write fails, the whole transaction rolls back.
    // "ghost" passes the role check (mock user) but has no row in Users,
    // so saveAuditLog() throws after the ledger rows were saved.
    // ------------------------------------------------------------------
    @Test
    @WithMockUser(username = "ghost", roles = "ACCOUNTANT")
    void ledgerChangeIsRolledBackWhenAuditRowCannotBeWritten() {
        long auditBefore = count("Audit_Logs");
        long txnBefore = count("ledger_transaction");
        long linesBefore = count("ledger_line");

        assertThatThrownBy(() -> service.postTransfer("unaudited", 1, 2, 500))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Authenticated user not found");

        assertThat(count("ledger_transaction")).isEqualTo(txnBefore);
        assertThat(count("ledger_line")).isEqualTo(linesBefore);
        assertThat(count("Audit_Logs")).isEqualTo(auditBefore);
    }

    // ------------------------------------------------------------------
    // Audit rows cannot be altered after the fact (V1 immutability trigger)
    // ------------------------------------------------------------------
    @Test
    void auditRowsCannotBeUpdatedOrDeleted() {
        service.postTransfer("make sure a row exists", 1, 2, 100);

        int logNum = jdbc.queryForObject(
                "SELECT MAX(log_num) FROM Audit_Logs", Integer.class);

        assertThatThrownBy(() -> jdbc.update(
                "UPDATE Audit_Logs SET after_change = 'tampered' WHERE log_num = ?",
                logNum))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("forbidden");

        assertThatThrownBy(() -> jdbc.update(
                "DELETE FROM Audit_Logs WHERE log_num = ?", logNum))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("forbidden");

        String after = jdbc.queryForObject(
                "SELECT after_change FROM Audit_Logs WHERE log_num = ?",
                String.class, logNum);
        assertThat(after).doesNotContain("tampered");
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }
}