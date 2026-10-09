package za.co.securebank.securebank.beneficiary;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.securebank.securebank.auth.StepUpService;
import za.co.securebank.securebank.common.ApiException;

import java.time.Instant;
import java.util.List;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaries;
    private final StepUpService stepUp;

    public BeneficiaryService(BeneficiaryRepository beneficiaries, StepUpService stepUp) {
        this.beneficiaries = beneficiaries;
        this.stepUp = stepUp;
    }

    public record AddRequest(
            @NotBlank @Size(min = 2, max = 60)
            @Pattern(regexp = "^[\\p{L}0-9 .'&-]+$", message = "contains invalid characters")
            String name,
            @NotBlank @Size(max = 60)
            @Pattern(regexp = "^[\\p{L}0-9 .'&-]+$", message = "contains invalid characters")
            String bankName,
            @NotBlank @Pattern(regexp = "\\d{8,16}", message = "must be 8 to 16 digits")
            String accountNumber
    ) {}

    public record BeneficiaryView(Long id, String name, String bankName, String accountNumber, Instant createdAt) {}

    @Transactional(readOnly = true)
    public List<BeneficiaryView> list(String email) {
        return beneficiaries.findByCustomerEmailOrderByNameAsc(email).stream().map(this::view).toList();
    }

    @Transactional
    public BeneficiaryView add(String email, AddRequest req, HttpSession session) {
        stepUp.requireVerified(session);
        if (beneficiaries.existsByCustomerEmailAndAccountNumber(email, req.accountNumber())) {
            throw new ApiException(HttpStatus.CONFLICT, "Beneficiary already saved");
        }
        Beneficiary saved = beneficiaries.save(new Beneficiary(
                email, req.name().trim(), req.bankName().trim(), req.accountNumber()));
        stepUp.consume(session);
        return view(saved);
    }

    @Transactional
    public boolean remove(String email, Long id) {
        return beneficiaries.findByIdAndCustomerEmail(id, email)
                .map(b -> {
                    beneficiaries.delete(b);
                    return true;
                })
                .orElse(false);
    }

    private BeneficiaryView view(Beneficiary b) {
        return new BeneficiaryView(b.getId(), b.getName(), b.getBankName(), b.getAccountNumber(), b.getCreatedAt());
    }
}
