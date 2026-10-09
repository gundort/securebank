package za.co.securebank.securebank.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.securebank.securebank.customer.Customer;
import za.co.securebank.securebank.customer.CustomerRepository;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CustomerRepository customers;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginService loginService;

    public AuthController(CustomerRepository customers,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager,
                          LoginService loginService) {
        this.customers = customers;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.loginService = loginService;
    }

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Size(min = 10, max = 72)
            @Pattern(regexp = ".*[A-Z].*", message = "must contain an uppercase letter")
            @Pattern(regexp = ".*[a-z].*", message = "must contain a lowercase letter")
            @Pattern(regexp = ".*\\d.*", message = "must contain a digit")
            String password
    ) {}

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    public record VerifyRequest(@NotBlank @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String code,
                                boolean trustDevice) {}

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        if (!customers.existsByEmail(req.email().toLowerCase())) {
            customers.save(new Customer(req.email(), req.fullName(),
                    passwordEncoder.encode(req.password()), Customer.Role.CUSTOMER));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Registration received"));
    }

    @PostMapping("/login")
    public LoginService.LoginResult login(@Valid @RequestBody LoginRequest req,
                                          HttpServletRequest request,
                                          HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().toLowerCase(), req.password()));
        return loginService.afterPassword(auth, request, response);
    }

    @PostMapping("/2fa/verify")
    public LoginService.LoginResult verify(@Valid @RequestBody VerifyRequest req,
                                           HttpServletRequest request,
                                           HttpServletResponse response) {
        return loginService.verify(req.code(), req.trustDevice(), request, response);
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication auth) {
        return customers.findByEmail(auth.getName())
                .map(c -> ResponseEntity.ok(Map.of(
                        "email", c.getEmail(),
                        "fullName", c.getFullName(),
                        "role", c.getRole().name())))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }
}
