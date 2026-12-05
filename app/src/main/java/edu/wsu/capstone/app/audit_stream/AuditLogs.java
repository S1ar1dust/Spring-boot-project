package edu.wsu.capstone.app.audit_stream;

import jakarta.persistence.*;
import java.time.Instant;
import jakarta.validation.constraints.NotNull;

/*
    log_num int primary key unique not null generated always as identity,
    user_id int references Users(user_id) not null,
    action_id int references Actions(action_id) not null,
    target_table_name varchar(50) not null,
    before_change varchar(255) not null,
    after_change varchar(255) not null,
    validation_hash varchar(64) not null,
    previous_hash varchar(64) not null,
    created_at timestamptz not null default now()
*/

@Entity
@Table(name = "Audit_Logs")
public class AuditLogs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int log_num;

    @NotNull
    @Column(name = "user_id", nullable = false)
    private int userId;

    @NotNull
    @Column(name = "action_id", nullable = false)
    private int actionId;

    @NotNull
    @Column(name = "target_table_name", nullable = false)
    private String targetTableName;

    @Column(nullable = false)
    private String before_change;

    @Column(nullable = false)
    private String after_change;

    @Column(nullable = false)
    private String validation_hash;

    @Column(nullable = false)
    private String previous_hash;

    @Column(name = "created_at", nullable = false)
    private Instant created_at = Instant.now();

    protected AuditLogs() {}
    public AuditLogs(int userId, int actionId, String targetTableName, String before_change, String after_change, String validation_hash, String previous_hash) {
        this.userId = userId;
        this.actionId = actionId;
        this.targetTableName = targetTableName;
        this.before_change = before_change;
        this.after_change = after_change;
        this.validation_hash = validation_hash;
        this.previous_hash = previous_hash;
    }

    public int getLogNum() { return log_num; }
    public int getUserId() { return userId; }
    public int getActionId() { return actionId; }
    public String getTargetTableName() { return targetTableName; }
    public String getBeforeChange() { return before_change; }
    public String getAfterChange() { return after_change; }
    public String getValidationHash() { return validation_hash; }
    public String getPreviousHash() { return previous_hash; }
    public Instant getCreatedAt() { return created_at; }
}
