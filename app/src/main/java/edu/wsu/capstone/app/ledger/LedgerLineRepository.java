package edu.wsu.capstone.app.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface LedgerLineRepository extends JpaRepository<LedgerLine, UUID> {
    List<LedgerLine> findByTxnId(UUID txnId);

    Optional<LedgerLine> findByTxnIdAndAccountAndAmountCents(UUID txnId, String account, Long amountCents);
}
