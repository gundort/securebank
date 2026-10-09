package za.co.securebank.securebank.beneficiary;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService service;

    public BeneficiaryController(BeneficiaryService service) {
        this.service = service;
    }

    @GetMapping
    public List<BeneficiaryService.BeneficiaryView> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PostMapping
    public ResponseEntity<BeneficiaryService.BeneficiaryView> add(
            @Valid @RequestBody BeneficiaryService.AddRequest req,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.add(auth.getName(), req, request.getSession(false)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id, Authentication auth) {
        return service.remove(auth.getName(), id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
