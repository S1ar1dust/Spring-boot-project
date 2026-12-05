package edu.wsu.capstone.app.ledger;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionMemoHistoryRepository
        extends JpaRepository<TransactionMemoHistory, UUID> {
        @Query("""
            SELECT h
            FROM TransactionMemoHistory h
            JOIN FETCH h.user
            JOIN FETCH h.transaction
            LEFT JOIN FETCH h.oldFromAccount
            LEFT JOIN FETCH h.newFromAccount
            LEFT JOIN FETCH h.oldToAccount
            LEFT JOIN FETCH h.newToAccount
            WHERE h.transaction.id = :txnId
            ORDER BY h.changedAt DESC
        """)


    List<TransactionMemoHistory> findHistoryWithDetails(
        @Param("txnId") UUID txnId);
}