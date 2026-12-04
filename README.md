# SecureBank

A Java / Spring Boot & Maven banking application featuring authentication, step-up verification, account and beneficiary management, and payment/transfer services.

## Project Structure
- `auth/` & `security/` — Login flow, OTP sending, step-up verification, and security configuration
- `account/` & `customer/` — Account and customer models, repositories, and controllers
- `beneficiary/` — Beneficiary management
- `transaction/` — Payments, transfers, and transaction history

## Running Locally
```bash
./mvnw spring-boot:run

