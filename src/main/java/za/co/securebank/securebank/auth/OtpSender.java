package za.co.securebank.securebank.auth;

public interface OtpSender {

    void send(String email, String code);
}
