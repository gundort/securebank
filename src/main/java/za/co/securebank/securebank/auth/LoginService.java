package za.co.securebank.securebank.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import za.co.securebank.securebank.common.ApiException;
import za.co.securebank.securebank.common.Hashing;
import za.co.securebank.securebank.security.TrustedDeviceService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

@Service
public class LoginService {

    private static final String PENDING_EMAIL = "2fa.email";
    private static final String PENDING_HASH = "2fa.hash";
    private static final String PENDING_EXPIRY = "2fa.expiry";
    private static final String PENDING_ATTEMPTS = "2fa.attempts";
    private static final String DEVICE_COOKIE = "sb_device";
    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration DEVICE_TTL = Duration.ofDays(30);
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HttpSessionSecurityContextRepository CONTEXT_REPOSITORY =
            new HttpSessionSecurityContextRepository();

    private final OtpSender otpSender;
    private final TrustedDeviceService devices;
    private final UserDetailsService userDetailsService;

    public LoginService(OtpSender otpSender, TrustedDeviceService devices, UserDetailsService userDetailsService) {
        this.otpSender = otpSender;
        this.devices = devices;
        this.userDetailsService = userDetailsService;
    }

    public record LoginResult(String status) {}

    public LoginResult afterPassword(Authentication auth, HttpServletRequest req, HttpServletResponse res) {
        String email = auth.getName();
        if (devices.isTrusted(email, deviceCookie(req))) {
            complete(auth, req, res);
            return new LoginResult("AUTHENTICATED");
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        HttpSession session = freshSession(req);
        session.setAttribute(PENDING_EMAIL, email);
        session.setAttribute(PENDING_HASH, Hashing.sha256Hex(code));
        session.setAttribute(PENDING_EXPIRY, Instant.now().plus(OTP_TTL));
        session.setAttribute(PENDING_ATTEMPTS, 0);
        otpSender.send(email, code);
        return new LoginResult("TWO_FACTOR_REQUIRED");
    }

    public LoginResult verify(String code, boolean trustDevice, HttpServletRequest req, HttpServletResponse res) {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(PENDING_EMAIL) == null) {
            throw expired();
        }
        String email = (String) session.getAttribute(PENDING_EMAIL);
        Instant expiry = (Instant) session.getAttribute(PENDING_EXPIRY);
        int attempts = (Integer) session.getAttribute(PENDING_ATTEMPTS) + 1;
        if (Instant.now().isAfter(expiry) || attempts > MAX_ATTEMPTS) {
            session.invalidate();
            throw expired();
        }
        session.setAttribute(PENDING_ATTEMPTS, attempts);

        byte[] expected = ((String) session.getAttribute(PENDING_HASH)).getBytes(StandardCharsets.UTF_8);
        byte[] actual = Hashing.sha256Hex(code).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect code");
        }

        UserDetails user = userDetailsService.loadUserByUsername(email);
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
        complete(auth, req, res);
        if (trustDevice) {
            issueDeviceCookie(email, req, res);
        }
        return new LoginResult("AUTHENTICATED");
    }

    private void complete(Authentication auth, HttpServletRequest req, HttpServletResponse res) {
        freshSession(req);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        CONTEXT_REPOSITORY.saveContext(ctx, req, res);
    }

    private HttpSession freshSession(HttpServletRequest req) {
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        return req.getSession(true);
    }

    private String deviceCookie(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
                .filter(c -> DEVICE_COOKIE.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private void issueDeviceCookie(String email, HttpServletRequest req, HttpServletResponse res) {
        String agent = req.getHeader(HttpHeaders.USER_AGENT);
        String label = agent == null ? "Unknown device" : agent.substring(0, Math.min(agent.length(), 120));
        String token = devices.register(email, label);
        ResponseCookie cookie = ResponseCookie.from(DEVICE_COOKIE, token)
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/")
                .maxAge(DEVICE_TTL)
                .build();
        res.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private ApiException expired() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Verification expired. Please sign in again.");
    }
}
