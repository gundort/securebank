package za.co.securebank.securebank.account;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountRepository accounts;

    public AccountController(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public record AccountView(Long id, String accountNumber, String type, BigDecimal balance) {
        static AccountView of(Account a) {
            return new AccountView(a.getId(), a.getAccountNumber(), a.getType().name(), a.getBalance());
        }
    }

    @GetMapping
    public List<AccountView> list(Authentication auth) {
        return accounts.findByOwnerEmail(auth.getName()).stream().map(AccountView::of).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountView> get(@PathVariable Long id, Authentication auth) {
        return accounts.findByIdAndOwnerEmail(id, auth.getName())
                .map(a -> ResponseEntity.ok(AccountView.of(a)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
