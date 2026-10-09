package za.co.securebank.securebank.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/step-up")
public class StepUpController {

    private final StepUpService stepUp;

    public StepUpController(StepUpService stepUp) {
        this.stepUp = stepUp;
    }

    public record CodeRequest(@NotBlank @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String code) {}

    @PostMapping("/request")
    public Map<String, String> request(Authentication auth, HttpServletRequest request) {
        stepUp.request(auth.getName(), request.getSession());
        return Map.of("status", "CODE_SENT");
    }

    @PostMapping("/verify")
    public Map<String, String> verify(@Valid @RequestBody CodeRequest req, HttpServletRequest request) {
        stepUp.verify(req.code(), request.getSession());
        return Map.of("status", "VERIFIED");
    }
}
