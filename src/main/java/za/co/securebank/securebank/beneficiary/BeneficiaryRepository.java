package za.co.securebank.securebank.beneficiary;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findByCustomerEmailOrderByNameAsc(String customerEmail);

    Optional<Beneficiary> findByIdAndCustomerEmail(Long id, String customerEmail);

    boolean existsByCustomerEmailAndAccountNumber(String customerEmail, String accountNumber);
}
