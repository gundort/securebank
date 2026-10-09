package za.co.securebank.securebank.transaction;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.securebank.securebank.account.Account;
import za.co.securebank.securebank.customer.Customer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionHistoryService {

    private static final ZoneId SA = ZoneId.of("Africa/Johannesburg");

    private final TransactionRepository transactions;

    public TransactionHistoryService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public record Filter(Long accountId, LocalDate from, LocalDate to,
                         BigDecimal minAmount, BigDecimal maxAmount,
                         Transaction.Kind kind, String q) {}

    public record TransactionView(String reference, String direction,
                                  String fromAccountNumber, String toAccountNumber,
                                  BigDecimal amount, String description,
                                  String kind, String status, Instant createdAt) {}

    public record PageView(List<TransactionView> items, int page, int size, long total) {}

    @Transactional(readOnly = true)
    public PageView search(String email, Filter filter, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        Page<Transaction> result = transactions.findAll(
                spec(email, filter), PageRequest.of(safePage, safeSize, sort));
        List<TransactionView> items = result.getContent().stream()
                .map(t -> view(t, filter.accountId()))
                .toList();
        return new PageView(items, safePage, safeSize, result.getTotalElements());
    }

    private Specification<Transaction> spec(String email, Filter f) {
        return (root, query, cb) -> {
            Join<Transaction, Account> fromAcc = root.join("fromAccount");
            Join<Account, Customer> fromOwner = fromAcc.join("owner");
            Join<Transaction, Account> toAcc = root.join("toAccount", JoinType.LEFT);
            Join<Account, Customer> toOwner = toAcc.join("owner", JoinType.LEFT);

            List<Predicate> p = new ArrayList<>();
            p.add(cb.or(cb.equal(fromOwner.get("email"), email),
                        cb.equal(toOwner.get("email"), email)));

            if (f.accountId() != null) {
                p.add(cb.or(cb.equal(fromAcc.get("id"), f.accountId()),
                            cb.equal(toAcc.get("id"), f.accountId())));
            }
            if (f.from() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"),
                        f.from().atStartOfDay(SA).toInstant()));
            }
            if (f.to() != null) {
                p.add(cb.lessThan(root.<Instant>get("createdAt"),
                        f.to().plusDays(1).atStartOfDay(SA).toInstant()));
            }
            if (f.minAmount() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("amount"), f.minAmount()));
            }
            if (f.maxAmount() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("amount"), f.maxAmount()));
            }
            if (f.kind() != null) {
                p.add(cb.equal(root.get("kind"), f.kind()));
            }
            String q = f.q() == null ? "" : f.q().trim();
            if (q.length() > 60) {
                q = q.substring(0, 60);
            }
            if (!q.isEmpty()) {
                String pattern = "%" + q.toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("reference")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), pattern)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private TransactionView view(Transaction t, Long accountId) {
        String direction = t.getKind() != Transaction.Kind.TRANSFER ? "DEBIT" : accountId == null ? "INTERNAL"
                : t.getFromAccount().getId().equals(accountId) ? "DEBIT" : "CREDIT";
        return new TransactionView(
                t.getReference(),
                direction,
                t.getFromAccount().getAccountNumber(),
                t.getToAccount() == null ? t.getPayeeAccountNumber() : t.getToAccount().getAccountNumber(),
                t.getAmount(),
                t.getDescription(),
                t.getKind().name(),
                t.getStatus().name(),
                t.getCreatedAt());
    }
}
