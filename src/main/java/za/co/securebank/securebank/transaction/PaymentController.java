package za.co.securebank.securebank.transaction;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.securebank.securebank.common.ApiException;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    public ResponseEntity<PaymentService.PaymentReceipt> pay(
            @Valid @RequestBody PaymentService.PaymentRequest req,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication auth) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > 64) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Idempotency-Key");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(payments.pay(auth.getName(), req, idempotencyKey));
    }
}
