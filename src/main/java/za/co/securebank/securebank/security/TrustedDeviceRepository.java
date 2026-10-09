package za.co.securebank.securebank.security;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TrustedDeviceRepository extends JpaRepository<TrustedDevice, Long> {

    Optional<TrustedDevice> findByCustomerEmailAndTokenHash(String customerEmail, String tokenHash);

    List<TrustedDevice> findByCustomerEmail(String customerEmail);
}
