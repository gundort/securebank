package za.co.securebank.securebank.auth;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public class DevInboxOtpSender implements OtpSender {

    public record Message(String to, String subject, String body, Instant sentAt) {}

    private final Map<String, Deque<Message>> inbox = new ConcurrentHashMap<>();

    @Override
    public void send(String email, String code) {
        Deque<Message> box = inbox.computeIfAbsent(email, k -> new ConcurrentLinkedDeque<>());
        box.addFirst(new Message(email, "Your SecureBank verification code",
                "Your code is " + code + ". It expires in 5 minutes. Never share it with anyone.",
                Instant.now()));
        while (box.size() > 20) {
            box.removeLast();
        }
    }

    public List<Message> messagesFor(String email) {
        Deque<Message> box = inbox.get(email);
        return box == null ? List.of() : List.copyOf(box);
    }
}
