package za.co.securebank.securebank.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByOwnerEmail(String email);

    Optional<Account> findByIdAndOwnerEmail(Long id, String email);
}
