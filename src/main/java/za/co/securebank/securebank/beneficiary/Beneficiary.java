package za.co.securebank.securebank.beneficiary;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
    name = "beneficiaries",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_beneficiary_owner_account", columnNames = {"customer_email", "account_number"})
)
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_email", nullable = false, length = 255)
    private String customerEmail;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "bank_name", nullable = false, length = 60)
    private String bankName;

    @Column(name = "account_number", nullable = false, length = 16)
    private String accountNumber;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Beneficiary() {
    }

    public Beneficiary(String customerEmail, String name, String bankName, String accountNumber) {
        this.customerEmail = customerEmail;
        this.name = name;
        this.bankName = bankName;
        this.accountNumber = accountNumber;
    }

    public Long getId() { return id; }
    public String getCustomerEmail() { return customerEmail; }
    public String getName() { return name; }
    public String getBankName() { return bankName; }
    public String getAccountNumber() { return accountNumber; }
    public Instant getCreatedAt() { return createdAt; }
}
