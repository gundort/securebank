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
import za.co.securebank.securebank.beneficiary.Beneficiary;
import za.co.securebank.securebank.beneficiary.BeneficiaryRepository;
import za.co.securebank.securebank.common.ApiException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final AccountRepository accounts;
    private final BeneficiaryRepository beneficiaries;
    private final TransactionRepository transactions;

    public PaymentService(AccountRepository accounts, BeneficiaryRepository beneficiaries,
                          TransactionRepository transactions) {
        this.accounts = accounts;
        this.beneficiaries = beneficiaries;
        this.transactions = transactions;
    }

    public record PaymentRequest(
            @NotNull Long fromAccountId,
            @NotNull Long beneficiaryId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 140) String reference
    ) {}

    public record PaymentReceipt(
            String reference,
            String fromAccountNumber,
            String payeeName,
            String payeeAccountNumber,
            BigDecimal amount,
            String description,
            String status,
            Instant createdAt
    ) {}

    @Transactional
    public PaymentReceipt pay(String email, PaymentRequest req, String idempotencyKey) {
        Optional<Transaction> existing =
                transactions.findByCustomerEmailAndIdempotencyKey(email, idempotencyKey);
        if (existing.isPresent()) {
            return receipt(existing.get());
        }

        Account from = accounts.findByIdAndOwnerEmail(req.fromAccountId(), email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        Beneficiary payee = beneficiaries.findByIdAndCustomerEmail(req.beneficiaryId(), email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Beneficiary not found"));

        if (from.getOwner().isAccountFrozen()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account is frozen. Outgoing payments are blocked.");
        }

        BigDecimal amount = req.amount().setScale(2);
        from.debit(amount);

        String reference = "SB" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        Transaction tx = transactions.save(Transaction.payment(
                reference, from, payee.getName(), payee.getAccountNumber(),
                amount, req.reference(), email, idempotencyKey));
        return receipt(tx);
    }

    private PaymentReceipt receipt(Transaction tx) {
        return new PaymentReceipt(
                tx.getReference(),
                tx.getFromAccount().getAccountNumber(),
                tx.getPayeeName(),
                tx.getPayeeAccountNumber(),
                tx.getAmount(),
                tx.getDescription(),
                tx.getStatus().name(),
                tx.getCreatedAt());
    }
}
