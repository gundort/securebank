package za.co.securebank.securebank.auth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dev/inbox")
@ConditionalOnProperty(name = "securebank.dev-inbox", havingValue = "true")
public class DevInboxController {

    private final DevInboxOtpSender sender;

    public DevInboxController(DevInboxOtpSender sender) {
        this.sender = sender;
    }

    @GetMapping("/{email}")
    public List<DevInboxOtpSender.Message> inbox(@PathVariable String email) {
        return sender.messagesFor(email.toLowerCase());
    }
}
