
package edu.wsu.capstone.app.ledger;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ledger_line")
public class LedgerLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "txn_id", nullable = false)
    private UUID txnId;

    // Account name retained for compatibility with existing transactions.
    @Column(nullable = false)
    private String account;

    // References the actual Accounts table.
    @Column(name = "account_id")
    private Integer accountId;

    // Signed amount in cents.
    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    protected LedgerLine() {}

    // Original constructor used by Security and Testing.
    public LedgerLine(UUID txnId, String account, long amountCents) {
        this(txnId, account, null, amountCents);
    }

    // New constructor used by account-based transfers.
    public LedgerLine(
            UUID txnId,
            String account,
            Integer accountId,
            long amountCents) {
        this.txnId = txnId;
        this.account = account;
        this.accountId = accountId;
        this.amountCents = amountCents;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTxnId() {
        return txnId;
    }

    public String getAccount() {
        return account;
    }

    public Integer getAccountId() {
        return accountId;
    }

    public long getAmountCents() {
        return amountCents;
    }
}
