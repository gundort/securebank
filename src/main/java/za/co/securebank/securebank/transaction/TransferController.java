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
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transfers;

    public TransferController(TransferService transfers) {
        this.transfers = transfers;
    }

    @PostMapping
    public ResponseEntity<TransferService.TransferReceipt> transfer(
            @Valid @RequestBody TransferService.TransferRequest req,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication auth) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > 64) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Idempotency-Key");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transfers.transfer(auth.getName(), req, idempotencyKey));
    }
}
