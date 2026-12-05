package edu.wsu.capstone.app.ledger;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "ledger_transaction")
public class LedgerTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String memo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Transient
    private final List<LedgerLine> entries = new ArrayList<>();

    protected LedgerTransaction() {
    }

    public LedgerTransaction(String memo) {
        this.memo = memo;
    }

    public void addBalancedEntries(LedgerLine first, LedgerLine second) {
        if (first == null || second == null) {
            throw new IllegalArgumentException(
                    "Transaction entries are required");
        }

        if (first.getAmountCents() + second.getAmountCents() != 0) {
            throw new IllegalArgumentException(
                    "Transaction entries must balance to zero");
        }

        entries.add(first);
        entries.add(second);
    }

    public UUID getId() {
        return id;
    }

    public String getMemo() {
        return memo;
    }

    public void changeMemo(String memo) {
        if (memo == null || memo.isBlank()) {
            throw new IllegalArgumentException("Memo cannot be empty");
        }

        this.memo = memo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<LedgerLine> getEntries() {
        return List.copyOf(entries);
    }
}
