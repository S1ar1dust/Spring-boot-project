package edu.wsu.capstone.app.audit_stream;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface AuditLogsRepository extends JpaRepository<AuditLogs, Integer> {
    // Method to search for an audit log using the user's id, an action_id, and target_table_name
    List<AuditLogs> findByUserIdAndActionIdAndTargetTableName(Integer userId, Integer actionId, String targetTableName);

    // Query database table Audit_logs to get all logs
    @NativeQuery(value = "SELECT * FROM Audit_Logs")
    List<AuditLogs> fetchAllAuditLogs();

    // Query database table Audit_logs to get the last entry
    @NativeQuery("SELECT * FROM Audit_Logs ORDER BY log_num DESC LIMIT 1")
    Optional<AuditLogs> findLastAudit();
}
