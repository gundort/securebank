package za.co.securebank.securebank.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import za.co.securebank.securebank.account.Account;
import za.co.securebank.securebank.account.AccountRepository;
import za.co.securebank.securebank.customer.Customer;
import za.co.securebank.securebank.customer.CustomerRepository;
import za.co.securebank.securebank.transaction.Transaction;
import za.co.securebank.securebank.transaction.TransactionRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "Demo12345678";
    private static final String THANDI = "thandi@securebank.demo";
    private static final String SIPHO = "sipho@securebank.demo";

    private final CustomerRepository customers;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final PasswordEncoder encoder;

    public DemoDataSeeder(CustomerRepository customers, AccountRepository accounts,
                          TransactionRepository transactions, PasswordEncoder encoder) {
        this.customers = customers;
        this.accounts = accounts;
        this.transactions = transactions;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (customers.existsByEmail(THANDI)) {
            return;
        }
        List<Account> t = seed(THANDI, "Thandi Nkosi", "1000000001", "1000000002", "12450.75", "48200.00");
        Account tCheque = t.get(0);
        Account tSavings = t.get(1);
        tx(THANDI, "seed-t1", tCheque, tSavings, "2500.00", "Monthly savings", 2);
        tx(THANDI, "seed-t2", tSavings, tCheque, "800.00", "Cover car service", 9);
        tx(THANDI, "seed-t3", tCheque, tSavings, "1500.00", "Holiday fund", 16);
        tx(THANDI, "seed-t4", tCheque, tSavings, "350.50", "Emergency fund top-up", 24);
        tx(THANDI, "seed-t5", tSavings, tCheque, "5000.00", "Rent buffer", 31);
        tx(THANDI, "seed-t6", tCheque, tSavings, "2500.00", "Monthly savings", 33);
        tx(THANDI, "seed-t7", tCheque, tSavings, "120.00", "Round-up savings", 40);

        List<Account> s = seed(SIPHO, "Sipho Dlamini", "1000000003", "1000000004", "3820.10", "15000.00");
        tx(SIPHO, "seed-s1", s.get(0), s.get(1), "600.00", "School fees reserve", 4);
        tx(SIPHO, "seed-s2", s.get(1), s.get(0), "250.00", "Groceries top-up", 12);
        tx(SIPHO, "seed-s3", s.get(0), s.get(1), "1000.00", "Monthly savings", 27);
    }

    private List<Account> seed(String email, String name, String chequeNo, String savingsNo,
                               String chequeBalance, String savingsBalance) {
        Customer c = customers.save(new Customer(email, name, encoder.encode(DEMO_PASSWORD), Customer.Role.CUSTOMER));
        Account cheque = accounts.save(new Account(chequeNo, Account.Type.CHEQUE, new BigDecimal(chequeBalance), c));
        Account savings = accounts.save(new Account(savingsNo, Account.Type.SAVINGS, new BigDecimal(savingsBalance), c));
        return List.of(cheque, savings);
    }

    private void tx(String email, String key, Account from, Account to,
                    String amount, String description, int daysAgo) {
        String reference = "SB" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        Transaction t = new Transaction(reference, from, to, new BigDecimal(amount), description, email, key);
        t.backdateForDemo(Instant.now().minus(daysAgo, ChronoUnit.DAYS));
        transactions.save(t);
    }
}
