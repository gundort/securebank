package za.co.securebank.securebank.transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import za.co.securebank.securebank.account.Account;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "transactions",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_tx_reference", columnNames = "reference"),
        @UniqueConstraint(name = "uk_tx_idempotency", columnNames = {"customer_email", "idempotency_key"})
    }
)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_account_id", nullable = false)
    private Account fromAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_account_id")
    private Account toAccount;

    @Column(name = "payee_name", length = 60)
    private String payeeName;

    @Column(name = "payee_account_number", length = 16)
    private String payeeAccountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 140)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Kind kind = Kind.TRANSFER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.COMPLETED;

    @Column(name = "customer_email", nullable = false, length = 255)
    private String customerEmail;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Transaction() {
    }

    public Transaction(String reference, Account fromAccount, Account toAccount, BigDecimal amount,
                       String description, String customerEmail, String idempotencyKey) {
        this.reference = reference;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.description = description;
        this.customerEmail = customerEmail;
        this.idempotencyKey = idempotencyKey;
    }

    public static Transaction payment(String reference, Account fromAccount, String payeeName,
                                      String payeeAccountNumber, BigDecimal amount, String description,
                                      String customerEmail, String idempotencyKey) {
        Transaction t = new Transaction(reference, fromAccount, null, amount, description,
                customerEmail, idempotencyKey);
        t.kind = Kind.PAYMENT;
        t.payeeName = payeeName;
        t.payeeAccountNumber = payeeAccountNumber;
        return t;
    }

    public void backdateForDemo(Instant when) {
        this.createdAt = when;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Account getFromAccount() { return fromAccount; }
    public Account getToAccount() { return toAccount; }
    public String getPayeeName() { return payeeName; }
    public String getPayeeAccountNumber() { return payeeAccountNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Kind getKind() { return kind; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public enum Kind { TRANSFER, PAYMENT, RECURRING }

    public enum Status { COMPLETED }
}
