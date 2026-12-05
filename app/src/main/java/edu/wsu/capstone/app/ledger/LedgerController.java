
package edu.wsu.capstone.app.ledger;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/transactions")
public class LedgerController {

    private final LedgerService service;
    private final AccountRepository accounts;

    public LedgerController(
            LedgerService service,
            AccountRepository accounts) {
        this.service = service;
        this.accounts = accounts;
    }

    public record AccountView(
            Integer accountId,
            String name,
            Integer entityId) {}

    public record TxnView(UUID id, String memo) {
        static TxnView of(LedgerTransaction t) {
            return new TxnView(t.getId(), t.getMemo());
        }
    }

    public record SimplePost(
            @NotBlank String memo,
            @NotNull Integer fromAccountId,
            @NotNull Integer toAccountId,
            @Positive long amountCents) {}

    public record UpdateTransaction(
        @NotBlank String memo,
        @NotNull Integer fromAccountId,
        @NotNull Integer toAccountId,
        @Positive long amountCents) {}

    
    public record TransactionHistoryView(
        UUID id,
        UUID transactionId,
        Integer userId,
        String username,
        String oldMemo,
        String newMemo,

        Integer oldFromAccountId,
        Integer newFromAccountId,
        Integer oldToAccountId,
        Integer newToAccountId,

        String oldFromAccountName,
        String newFromAccountName,
        String oldToAccountName,
        String newToAccountName,

        long oldAmountCents,
        long newAmountCents,
        OffsetDateTime changedAt
    ) {}


    @GetMapping
    public List<LedgerService.TransactionView> list() {
        return service.listWithEntries();
    }

    @GetMapping("/accounts")
    public List<AccountView> accounts() {
        return accounts.findAll().stream()
                .map(account -> new AccountView(
                        account.getAccountId(),
                        account.getName(),
                        account.getEntityId()
                ))
                .toList();
    }

    @PostMapping
    public TxnView post(@Valid @RequestBody SimplePost body) {
        return TxnView.of(
                service.postTransfer(
                        body.memo(),
                        body.fromAccountId(),
                        body.toAccountId(),
                        body.amountCents()
                )
        );
    }

    // Update transaction memo
    @PatchMapping("/{id}")
    public TxnView updateTransaction(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTransaction body) {

        return TxnView.of(
                service.updateTransaction(
                        id,
                        body.memo(),
                        body.fromAccountId(),
                        body.toAccountId(),
                        body.amountCents()
                )
        );
    }

    // Retrieve transaction memo change history
    @GetMapping("/{id}/memo-history")
    public List<TransactionHistoryView> memoHistory(
            @PathVariable UUID id) {
        return service.getTransactionHistory(id).stream()          
        .map(h -> new TransactionHistoryView(
                h.getId(),
                h.getTransaction().getId(),
                h.getUser().getUserId(),
                h.getUser().getUsername(),
                h.getOldMemo(),
                h.getNewMemo(),

                h.getOldFromAccountId(),
                h.getNewFromAccountId(),
                h.getOldToAccountId(),
                h.getNewToAccountId(),

                h.getOldFromAccount() != null
                        ? h.getOldFromAccount().getName() : null,

                h.getNewFromAccount() != null
                        ? h.getNewFromAccount().getName() : null,

                h.getOldToAccount() != null
                        ? h.getOldToAccount().getName() : null,

                h.getNewToAccount() != null
                        ? h.getNewToAccount().getName() : null,

                h.getOldAmountCents(),
                h.getNewAmountCents(),
                h.getChangedAt()
        )).toList();
    }
}
