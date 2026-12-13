# Etiqa+ eMoney Payout System

SCSE3203 Special Topics in Software Engineering · Universiti Teknologi Malaysia · Group ERROR_503

This academic prototype connects customer sign-in, payout submission, Claims / Finance approval, compliance screening, and eMoney wallet credit. All identities, policies and payments in the demo are fictional.

## Stack

Java 21, Spring Boot 4.1.1, Spring MVC, Thymeleaf, Bootstrap 5, Spring Security, Jakarta Bean Validation, Spring Data JPA, Hibernate, Flyway and MySQL 8.4. Maven Wrapper runs the build. The tests use JUnit Jupiter 5, Mockito and MockMvc.

| Module | Phase 1 workflow |
|---|---|
| User Access & Authentication | Username and BCrypt password, one-time verification code, role routing and logout |
| Payout Submission & Tracking | Refund, claim and surplus/reward submissions, evidence, history and status timeline |
| Wallet & Fund Management | Available balance, incoming payout transactions and duplicate-credit protection |
| Payout Validation & Processing | Policy and evidence review, eligibility decision, approval and local payment confirmation |
| Compliance & Financial Reconciliation | Approve-triggered simulated screening, review queue and result history |

## Set up on Windows

1. Install a JDK 21 distribution and MySQL Community Server 8.4. In PowerShell, set `JAVA_HOME` to the JDK directory and check the wrapper. A separate Maven installation is optional. The first build requires access to Maven Central.

   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-21'
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   java -version
   .\mvnw.cmd --version
   ```

2. Start MySQL. From a MySQL administrator session, create the application schema and an account restricted to that schema. Choose a local password and replace the sample text.

   ```sql
   CREATE DATABASE etiqa_emoney CHARACTER SET utf8mb4;
   CREATE USER 'etiqa_app'@'127.0.0.1' IDENTIFIED BY 'REPLACE_WITH_YOUR_LOCAL_PASSWORD';
   GRANT ALL PRIVILEGES ON etiqa_emoney.* TO 'etiqa_app'@'127.0.0.1';
   ```

3. Set the connection in the PowerShell window you use to start the project. Flyway creates the tables at startup. Demo mode seeds the accounts and sample records on first start.

   ```powershell
   $env:ETIQA_DB_URL = 'jdbc:mysql://127.0.0.1:3306/etiqa_emoney'
   $env:ETIQA_DB_USER = 'etiqa_app'
   $env:ETIQA_DB_PASSWORD = 'REPLACE_WITH_YOUR_LOCAL_PASSWORD'
   $env:ETIQA_DEMO_ENABLED = 'true'
   .\mvnw.cmd spring-boot:run
   ```

4. Open [the local sign-in page](http://127.0.0.1:8080/login). Set `ETIQA_PORT` to use another port. See [.env.example](.env.example) for the configuration names.

### Demo sign-in

The password for all three fictional accounts is `EtiqaDemo!26`.

| Username | Role | Demo purpose |
|---|---|---|
| `alyssa` | Customer | Regular payout submission, status tracking and wallet credit |
| `imran` | Customer | Fictional sanctions fixture, with a pending and a flagged request |
| `finance` | Claims / Finance | Eligibility, approvals, compliance reports and audit history |

After entering the password, read the six-digit `[LOCAL DEMO MAILBOX]` code for the corresponding `@demo.example` address in the running application's console. The code expires after five minutes. A failed verification consumes the challenge. Use a second browser profile or a private window to switch roles while keeping the customer view open.

### Build and test

```powershell
.\mvnw.cmd clean verify
```

The default tests use a temporary H2 database and skip the two InnoDB-specific concurrency tests. To run all tests with MySQL, create a **dedicated** schema such as `etiqa_test` and grant the test user privileges on it. These tests create fictional rows in the schema.

```powershell
$env:ETIQA_TEST_DB_URL = 'jdbc:mysql://127.0.0.1:3306/etiqa_test'
$env:ETIQA_TEST_DB_USER = 'etiqa_test'
$env:ETIQA_TEST_DB_PASSWORD = 'REPLACE_WITH_YOUR_LOCAL_TEST_PASSWORD'
.\mvnw.cmd clean verify
```

To run the packaged application, set the application environment variables above and run `java -jar target/emoney-payout-0.1.0.jar`.

## Phase 1 limits

- The app runs locally on loopback. The demo mailbox, sanctions list, policy database and payment confirmation are local fixtures. The dashboard and timeline deliver customer payment updates inside the app.
- Eligibility uses policy ownership, an active local po-licy, the required evidence and staff review. Attachments have format and size checks. Signature verification, malware scanning and trusted document retrieval belong to the next phase.
- Screening evaluates calendar-day and calendar-month payout totals in Malaysia time, account status and the fictional sanctions list. Demo thresholds default to RM 10,000/day and RM 30,000/month and can be configured with `ETIQA_DEMO_DAILY_LIMIT` and `ETIQA_DEMO_MONTHLY_LIMIT`. They are illustrative values.
- Withdrawal, reinvestment, advanced transaction monitoring, automated failure retries and reconciliation remain future work. Deployment, production performance and regulatory compliance are outside the validated scope.

## Lecturer and team material

- [Demonstration guide](docs/DEMO_GUIDE.md)
- [Implementation progress and test evidence](docs/IMPLEMENTATION_PROGRESS.md)
- [Requirements traceability](docs/REQUIREMENTS_TRACEABILITY.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Code walkthrough](docs/CODE_WALKTHROUGH.md)
- [Next phase](docs/NEXT_PHASE.md)
# Etiqa-
