package za.co.securebank.securebank.transaction;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.securebank.securebank.account.Account;
import za.co.securebank.securebank.account.AccountRepository;
import za.co.securebank.securebank.common.ApiException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public TransferService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    public record TransferRequest(
            @NotNull Long fromAccountId,
            @NotNull Long toAccountId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 140) String description
    ) {}

    public record TransferReceipt(
            String reference,
            String fromAccountNumber,
            String toAccountNumber,
            BigDecimal amount,
            String description,
            String status,
            Instant createdAt
    ) {}

    @Transactional
    public TransferReceipt transfer(String email, TransferRequest req, String idempotencyKey) {
        Optional<Transaction> existing =
                transactions.findByCustomerEmailAndIdempotencyKey(email, idempotencyKey);
        if (existing.isPresent()) {
            return receipt(existing.get());
        }

        if (req.fromAccountId().equals(req.toAccountId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose two different accounts");
        }

        Account from = accounts.findByIdAndOwnerEmail(req.fromAccountId(), email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        Account to = accounts.findByIdAndOwnerEmail(req.toAccountId(), email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));

        if (from.getOwner().isAccountFrozen()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account is frozen. Outgoing payments are blocked.");
        }

        BigDecimal amount = req.amount().setScale(2);
        from.debit(amount);
        to.credit(amount);

        String reference = "SB" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        Transaction tx = transactions.save(new Transaction(
                reference, from, to, amount, req.description(), email, idempotencyKey));
        return receipt(tx);
    }

    private TransferReceipt receipt(Transaction tx) {
        return new TransferReceipt(
                tx.getReference(),
                tx.getFromAccount().getAccountNumber(),
                tx.getToAccount() == null ? null : tx.getToAccount().getAccountNumber(),
                tx.getAmount(),
                tx.getDescription(),
                tx.getStatus().name(),
                tx.getCreatedAt());
    }
}
