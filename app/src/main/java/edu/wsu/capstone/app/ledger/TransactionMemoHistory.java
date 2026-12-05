
package edu.wsu.capstone.app.ledger;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import edu.wsu.capstone.app.user.Users;
import jakarta.persistence.*;

import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "transaction_memo_history")
public class TransactionMemoHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private LedgerTransaction transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    // Memo changes
    @Column(name = "old_memo", nullable = false)
    private String oldMemo;

    @Column(name = "new_memo", nullable = false)
    private String newMemo;

    // Account IDs
    @Column(name = "old_from_account_id")
    private Integer oldFromAccountId;

    @Column(name = "new_from_account_id")
    private Integer newFromAccountId;

    @Column(name = "old_to_account_id")
    private Integer oldToAccountId;

    @Column(name = "new_to_account_id")
    private Integer newToAccountId;

    // Account relationships (used to retrieve account names)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "old_from_account_id",
        insertable = false,
        updatable = false
    )
    private Account oldFromAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "new_from_account_id",
        insertable = false,
        updatable = false
    )
    private Account newFromAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "old_to_account_id",
        insertable = false,
        updatable = false
    )
    private Account oldToAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "new_to_account_id",
        insertable = false,
        updatable = false
    )
    private Account newToAccount;

    // Amount changes
    @Column(name = "old_amount_cents")
    private Long oldAmountCents;

    @Column(name = "new_amount_cents")
    private Long newAmountCents;

    @Column(name = "changed_at", nullable = false)
    private OffsetDateTime changedAt =
            OffsetDateTime.now(ZoneOffset.UTC);

    protected TransactionMemoHistory() {}

    public TransactionMemoHistory(
            LedgerTransaction transaction,
            Users user,
            String oldMemo,
            String newMemo,
            Integer oldFromAccountId,
            Integer newFromAccountId,
            Integer oldToAccountId,
            Integer newToAccountId,
            Long oldAmountCents,
            Long newAmountCents) {

        this.transaction = transaction;
        this.user = user;
        this.oldMemo = oldMemo;
        this.newMemo = newMemo;
        this.oldFromAccountId = oldFromAccountId;
        this.newFromAccountId = newFromAccountId;
        this.oldToAccountId = oldToAccountId;
        this.newToAccountId = newToAccountId;
        this.oldAmountCents = oldAmountCents;
        this.newAmountCents = newAmountCents;
    }

    public UUID getId() { return id; }
    public LedgerTransaction getTransaction() { return transaction; }
    public Users getUser() { return user; }
    public String getOldMemo() { return oldMemo; }
    public String getNewMemo() { return newMemo; }

    public Integer getOldFromAccountId() { return oldFromAccountId; }
    public Integer getNewFromAccountId() { return newFromAccountId; }
    public Integer getOldToAccountId() { return oldToAccountId; }
    public Integer getNewToAccountId() { return newToAccountId; }

    // Account relationship getters
    public Account getOldFromAccount() { return oldFromAccount; }
    public Account getNewFromAccount() { return newFromAccount; }
    public Account getOldToAccount() { return oldToAccount; }
    public Account getNewToAccount() { return newToAccount; }

    public Long getOldAmountCents() { return oldAmountCents; }
    public Long getNewAmountCents() { return newAmountCents; }
    public OffsetDateTime getChangedAt() { return changedAt; }
}
