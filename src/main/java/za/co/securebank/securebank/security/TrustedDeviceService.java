package za.co.securebank.securebank.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.securebank.securebank.common.Hashing;

import java.security.SecureRandom;
import java.util.Base64;

@Service
public class TrustedDeviceService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final TrustedDeviceRepository devices;

    public TrustedDeviceService(TrustedDeviceRepository devices) {
        this.devices = devices;
    }

    @Transactional
    public boolean isTrusted(String email, String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        return devices.findByCustomerEmailAndTokenHash(email, Hashing.sha256Hex(token))
                .map(d -> {
                    d.touch();
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public String register(String email, String label) {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        devices.save(new TrustedDevice(email, Hashing.sha256Hex(token), label));
        return token;
    }
}
