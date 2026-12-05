package edu.wsu.capstone.app.ledger;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.wsu.capstone.app.action.ActionsRepository;
import edu.wsu.capstone.app.audit_stream.AuditLogs;
import edu.wsu.capstone.app.audit_stream.AuditLogsRepository;
import edu.wsu.capstone.app.user.Users;
import edu.wsu.capstone.app.user.UsersRepository;
import edu.wsu.capstone.common.ApiException;

@Service
public class LedgerService {

    private final LedgerTransactionRepository txns;
    private final LedgerLineRepository lines;
    private final AuditLogsRepository audit;
    private final AccountRepository accounts;
    private final TransactionMemoHistoryRepository memoHistory;
    private final UsersRepository users;
    private final PasswordEncoder audit_hasher;
    private final ActionsRepository action;

    public LedgerService(
            LedgerTransactionRepository txns,
            LedgerLineRepository lines,
            AuditLogsRepository audit,
            AccountRepository accounts,
            TransactionMemoHistoryRepository memoHistory,
            UsersRepository users,
            @Qualifier("auditHasher") PasswordEncoder audit_hasher,
            ActionsRepository action) {
        this.txns = txns;
        this.lines = lines;
        this.audit = audit;
        this.accounts = accounts;
        this.memoHistory = memoHistory;
        this.users = users;
        this.audit_hasher = audit_hasher;
        this.action = action;
    }

    public record LineInput(String account, long amountCents) {}

    public record LineView(String account, Integer accountId, long amountCents) {}

    public record TransactionView(
            UUID id,
            String memo,
            Instant createdAt,
            List<LineView> entries) {}

    /**
     * Posts a balanced account-to-account transfer.
     */
    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")
    @Transactional
    public LedgerTransaction postTransfer(
            String memo,
            Integer fromAccountId,
            Integer toAccountId,
            long amountCents) {

        if (memo == null || memo.isBlank()) {
            throw new ApiException(422, "Transaction memo is required");
        }

        if (fromAccountId == null || toAccountId == null) {
            throw new ApiException(422, "Both account IDs are required");
        }

        if (fromAccountId.equals(toAccountId)) {
            throw new ApiException(
                    422,
                    "Source and destination accounts must be different");
        }

        if (amountCents <= 0) {
            throw new ApiException(422, "Transfer amount must be positive");
        }

        Account fromAccount = accounts.findById(fromAccountId)
                .orElseThrow(() ->
                        new ApiException(422, "Source account not found"));

        Account toAccount = accounts.findById(toAccountId)
                .orElseThrow(() ->
                        new ApiException(422, "Destination account not found"));

        LedgerTransaction txn = new LedgerTransaction(memo);

        LedgerLine outgoing = new LedgerLine(
                null,
                fromAccount.getName(),
                fromAccount.getAccountId(),
                -amountCents);

        LedgerLine incoming = new LedgerLine(
                null,
                toAccount.getName(),
                toAccount.getAccountId(),
                amountCents);

        txn.addBalancedEntries(outgoing, incoming);

        txn = txns.save(txn);

        for (LedgerLine entry : txn.getEntries()) {
            lines.save(new LedgerLine(
                    txn.getId(),
                    entry.getAccount(),
                    entry.getAccountId(),
                    entry.getAmountCents()));
        }

        saveAuditLog(
                "POST_TRANSACTION",
                "txn=" + txn.getId() + " memo=" + memo);

        return txn;
    }

    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','EMPLOYEE')")
    @Transactional(readOnly = true)
    public List<LedgerTransaction> list() {
        return txns.findAll();
    }

    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','EMPLOYEE')")
    @Transactional(readOnly = true)
    public List<TransactionView> listWithEntries() {

        return txns.findAll().stream()
                .map(txn -> {

                    List<LedgerLine> allLines =
                            lines.findByTxnId(txn.getId());

                    Map<Integer, Long> accountTotals = new LinkedHashMap<>();

                    Map<Integer, String> accountNames = new HashMap<>();

                    for (LedgerLine line : allLines) {

                        Integer accountId = line.getAccountId();

                        if (accountId == null) {
                            continue;
                        }

                        accountTotals.merge(
                                accountId,
                                line.getAmountCents(),
                                Long::sum
                        );

                        accountNames.put(accountId, line.getAccount());
                    }

                    List<LineView> currentEntries =
                            accountTotals.entrySet().stream()
                                    .filter(entry -> entry.getValue() != 0)
                                    .map(entry -> new LineView(
                                            accountNames.get(entry.getKey()),
                                            entry.getKey(),
                                            entry.getValue()
                                    ))
                                    .toList();

                    return new TransactionView(
                            txn.getId(),
                            txn.getMemo(),
                            txn.getCreatedAt(),
                            currentEntries
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public long ledgerNet() {
        return lines.findAll().stream()
                .mapToLong(LedgerLine::getAmountCents)
                .sum();
    }

    
        @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT')")
        @Transactional
        public LedgerTransaction updateTransaction(
                UUID txnId,
                String newMemo,
                Integer newFromAccountId,
                Integer newToAccountId,
                long newAmountCents) {

            LedgerTransaction txn = txns.findByIdForUpdate(txnId)
                    .orElseThrow(() ->
                            new ApiException(404, "Transaction not found"));

            if (newMemo == null || newMemo.isBlank()) {
                throw new ApiException(422, "Memo cannot be blank");
            }

            if (newFromAccountId == null || newToAccountId == null
                    || newFromAccountId.equals(newToAccountId)) {
                throw new ApiException(422, "Invalid source or destination accounts");
            }

            if (newAmountCents <= 0) {
                throw new ApiException(422, "Amount must be positive");
            }

            Account newFrom = accounts.findById(newFromAccountId)
                    .orElseThrow(() ->
                            new ApiException(422, "Source account not found"));

            Account newTo = accounts.findById(newToAccountId)
                    .orElseThrow(() ->
                            new ApiException(422, "Destination account not found"));

            newMemo = newMemo.trim();

            // Calculate the current effective transaction from ALL ledger entries.
            List<LedgerLine> oldLines = lines.findByTxnId(txnId);

            Map<Integer, Long> balances = new HashMap<>();

            for (LedgerLine line : oldLines) {
                if (line.getAccountId() == null) {
                    throw new ApiException(422,
                            "Transaction contains entries without account IDs");
                }

                balances.merge(
                        line.getAccountId(),
                        line.getAmountCents(),
                        Long::sum
                );
            }

            List<Map.Entry<Integer, Long>> effectiveLines =
                    balances.entrySet().stream()
                            .filter(e -> e.getValue() != 0)
                            .toList();

            if (effectiveLines.size() != 2) {
                throw new ApiException(422,
                        "Transaction does not have exactly two effective accounts");
            }

            Map.Entry<Integer, Long> outgoing = effectiveLines.stream()
                    .filter(e -> e.getValue() < 0)
                    .findFirst()
                    .orElseThrow(() ->
                            new ApiException(422, "Original source not found"));

            Map.Entry<Integer, Long> incoming = effectiveLines.stream()
                    .filter(e -> e.getValue() > 0)
                    .findFirst()
                    .orElseThrow(() ->
                            new ApiException(422, "Original destination not found"));

            long oldAmountCents = Math.abs(outgoing.getValue());

            if (incoming.getValue() != oldAmountCents) {
                throw new ApiException(422,
                        "Transaction is not balanced");
            }

            Integer oldFromAccountId = outgoing.getKey();
            Integer oldToAccountId = incoming.getKey();

            // Check whether anything actually changed.
            String oldMemo = txn.getMemo();

            if (oldMemo.equals(newMemo)
                    && oldFromAccountId.equals(newFromAccountId)
                    && oldToAccountId.equals(newToAccountId)
                    && oldAmountCents == newAmountCents) {
                return txn;
            }

            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            Users user = users.findByUsername(authentication.getName())
                    .orElseThrow(() ->
                            new ApiException(401, "Authenticated user not found"));

            // Save history BEFORE changing the transaction.
            memoHistory.save(new TransactionMemoHistory(
                    txn,
                    user,
                    oldMemo,
                    newMemo,
                    oldFromAccountId,
                    newFromAccountId,
                    oldToAccountId,
                    newToAccountId,
                    oldAmountCents,
                    newAmountCents
            ));

            // Reverse the currently effective transaction.
            lines.save(new LedgerLine(
                    txnId,
                    outgoing.getKey().toString(),
                    oldFromAccountId,
                    oldAmountCents
            ));

            lines.save(new LedgerLine(
                    txnId,
                    incoming.getKey().toString(),
                    oldToAccountId,
                    -oldAmountCents
            ));

            // Add the new corrected transaction.
            lines.save(new LedgerLine(
                    txnId,
                    newFrom.getName(),
                    newFrom.getAccountId(),
                    -newAmountCents
            ));

            lines.save(new LedgerLine(
                    txnId,
                    newTo.getName(),
                    newTo.getAccountId(),
                    newAmountCents
            ));

            txn.changeMemo(newMemo);

            saveAuditLog(
                    "UPDATE_TRANSACTION",
                    "txn=" + txnId
                            + " user=" + user.getUsername()
                            + " oldMemo=" + oldMemo
                            + " newMemo=" + newMemo
                            + " oldAmount=" + oldAmountCents
                            + " newAmount=" + newAmountCents
            );

            return txns.save(txn);
        }


    @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTANT','EMPLOYEE')")
    @Transactional(readOnly = true)
    public List<TransactionMemoHistory> getTransactionHistory(UUID txnId) {

        if (!txns.existsById(txnId)) {
            throw new ApiException(404, "Transaction not found");
        }

        return memoHistory.findHistoryWithDetails(txnId);
    }

    // Saves one entry to the Audit_Logs table using the same hashing steps as post()
    private void saveAuditLog(String before, String after) {

    int actionId = action.getActionIdByActionName("Transaction");

    Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

    if (authentication == null || !authentication.isAuthenticated()) {
        throw new ApiException(401, "No authenticated user found");
    }

    Users user = users.findByUsername(authentication.getName())
            .orElseThrow(() ->
                    new ApiException(401, "Authenticated user not found"));

    String currentHash;

    if (audit.fetchAllAuditLogs().isEmpty()) {
        StringKeyGenerator stringGenerator = KeyGenerators.string();
        currentHash = stringGenerator.generateKey();
    } else {
        currentHash = audit.findLastAudit()
                .orElseThrow()
                .getValidationHash();
    }

    audit.save(new AuditLogs(
            user.getUserId(),
            actionId,
            "LedgerLine",
            before,
            after,
            audit_hasher.encode(currentHash),
            currentHash
    ));
}
}