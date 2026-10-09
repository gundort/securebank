package za.co.securebank.securebank.auth;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import za.co.securebank.securebank.common.ApiException;
import za.co.securebank.securebank.common.Hashing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
public class StepUpService {

    private static final String HASH = "stepup.hash";
    private static final String EXPIRY = "stepup.expiry";
    private static final String ATTEMPTS = "stepup.attempts";
    private static final String VERIFIED_UNTIL = "stepup.verifiedUntil";
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration VERIFIED_TTL = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpSender otpSender;

    public StepUpService(OtpSender otpSender) {
        this.otpSender = otpSender;
    }

    public void request(String email, HttpSession session) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        session.setAttribute(HASH, Hashing.sha256Hex(code));
        session.setAttribute(EXPIRY, Instant.now().plus(CODE_TTL));
        session.setAttribute(ATTEMPTS, 0);
        session.removeAttribute(VERIFIED_UNTIL);
        otpSender.send(email, code);
    }

    public void verify(String code, HttpSession session) {
        String storedHash = (String) session.getAttribute(HASH);
        Instant expiry = (Instant) session.getAttribute(EXPIRY);
        if (storedHash == null || expiry == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request a verification code first");
        }
        int attempts = (Integer) session.getAttribute(ATTEMPTS) + 1;
        if (Instant.now().isAfter(expiry) || attempts > MAX_ATTEMPTS) {
            clearPending(session);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code expired. Request a new one.");
        }
        session.setAttribute(ATTEMPTS, attempts);

        boolean match = MessageDigest.isEqual(
                storedHash.getBytes(StandardCharsets.UTF_8),
                Hashing.sha256Hex(code).getBytes(StandardCharsets.UTF_8));
        if (!match) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Incorrect code");
        }
        clearPending(session);
        session.setAttribute(VERIFIED_UNTIL, Instant.now().plus(VERIFIED_TTL));
    }

    public void requireVerified(HttpSession session) {
        Instant until = session == null ? null : (Instant) session.getAttribute(VERIFIED_UNTIL);
        if (until == null || Instant.now().isAfter(until)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Step-up verification required");
        }
    }

    public void consume(HttpSession session) {
        if (session != null) {
            session.removeAttribute(VERIFIED_UNTIL);
        }
    }

    private void clearPending(HttpSession session) {
        session.removeAttribute(HASH);
        session.removeAttribute(EXPIRY);
        session.removeAttribute(ATTEMPTS);
    }
}
