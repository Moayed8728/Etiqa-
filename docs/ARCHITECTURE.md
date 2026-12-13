# Architecture

The project is a modular monolith with one Spring Boot process, one embedded Tomcat server and one MySQL database. The course brief calls for a Spring MVC application. The original SRS models a mobile client and separate payout microservice. Their responsibilities map to Thymeleaf pages and in-process services.

## Spring MVC request flow

```mermaid
flowchart LR
    B[Browser] --> S[Spring Security filters]
    S --> C[Spring MVC controller]
    C --> M[Model and Thymeleaf]
    M --> B
    C --> W[Business service]
    W --> R[Spring Data JPA repository]
    R --> D[(MySQL InnoDB)]
```

Controllers bind forms or query parameters and build view models. Services enforce workflow rules and delimit transactions. Repositories provide typed queries, entity graphs for view data and pessimistic write locks. Flyway creates the schema, and Hibernate validates it on startup. Open Session in View is disabled. POST actions use redirects and flash messages after a successful state change. Validation errors return the bound form with field or business messages.

The code sits under `src/main/java/com/etiqa/emoney`. Each business module uses a `controller`, `service`, `model` and `repository` package where applicable. DTOs live with their owning module. `security` owns the filter chain and session principal, `common` holds shared presentation and audit models, `config` contains the opt-in demo seed, and `exception` handles reusable workflow and web errors.

## Approve and settle

```mermaid
stateDiagram-v2
    [*] --> Submitted
    Submitted --> Rejected: Eligibility rejected
    Submitted --> Verified: Staff review
    Verified --> HighRisk: Approval signal triggers screening and a check fails
    Verified --> Approved: Approval signal triggers screening and checks pass
    Approved --> Processing: Start local execution
    Processing --> Completed: Confirm payment and credit wallet
    Processing --> Verified: Settlement transaction rolls back
```

The SRS use-case tables specify Submitted, Verified, Approved, and Completed. The state diagram also uses Created, Pending Verification and Authorized. Phase 1 displays Submitted while waiting for eligibility and Verified after eligibility, then preserves separate Approved and Processing timeline events. The local payment simulator confirms Processing and assigns a reference before the wallet service applies the credit. The transitions commit together, so the customer sees either Completed with the matching transaction or the previously committed state. If settlement fails, Finance receives an on-screen error and, when the database is available, a separate audit event. Completed payouts appear as payment notices on the customer's dashboard and request details.

The approval transaction takes a write lock on the payout row and then the customer row before screening. The customer lock serializes concurrent approvals that share daily and monthly totals. The transaction uses READ COMMITTED so a later approval reads the earlier approval's committed totals after it obtains the lock. The wallet service takes a write lock on the wallet and checks the existing credit. A unique payout foreign key in the ledger independently prevents a second entry. Wallet balance, ledger, approval, compliance report and success audit events commit atomically. The completion reference simulates a successful local execution and causes no external side effect if the database rolls back.

## Data relationships

```mermaid
erDiagram
    APP_USERS ||--o{ INSURANCE_POLICIES : owns
    APP_USERS ||--o{ PAYOUT_REQUESTS : submits
    APP_USERS ||--o| WALLETS : owns
    APP_USERS ||--o| DEMO_SANCTIONS : may_match
    INSURANCE_POLICIES ||--o{ PAYOUT_REQUESTS : covers
    PAYOUT_REQUESTS ||--o| SUPPORTING_DOCUMENTS : attaches
    PAYOUT_REQUESTS ||--o{ PAYOUT_STATUS_HISTORY : records
    PAYOUT_REQUESTS ||--o| APPROVALS : receives
    PAYOUT_REQUESTS ||--o| COMPLIANCE_REPORTS : receives
    PAYOUT_REQUESTS ||--o| WALLET_TRANSACTIONS : credits
    WALLETS ||--o{ WALLET_TRANSACTIONS : posts
    PAYOUT_REQUESTS ||--o{ AUDIT_EVENTS : records
    APP_USERS ||--o{ APPROVALS : authorizes
    APP_USERS ||--o{ COMPLIANCE_REPORTS : initiates
    APP_USERS ||--o{ AUDIT_EVENTS : acts
```

Roles are constrained by the Java `Role` enum, with Customer and Claims / Finance matching the documented people. UC011 designates the payout service as the screening actor. Claims / Finance sees the queue and reports and initiates screening using the approval operation. MySQL stores MYR amounts as fixed-point decimals and stores dates in UTC. Calendar boundaries and displayed times use Malaysia time.

## Security

Spring Security verifies BCrypt credentials and protects role-specific routes. The session only receives an authenticated principal after the MFA challenge is consumed successfully. Session identifiers rotate during sign-in, the CSRF token resets on completed sign-in, logout invalidates the session, and cookies are HttpOnly and SameSite=Lax. The app uses a five-minute, single-JVM attempt budget for usernames and source IPs. Demo mode disables real outbound delivery by design and delivers codes through the local console.

Customer ownership is part of each detail lookup for payouts, evidence and wallet transactions. Evidence is sized, checked against the extension and file header, stored in the database, and returned as an attachment from an authorized route. HTML renders user-supplied text escaped. Claims / Finance mutations also enforce role and reviewer identity in their service methods.

The transaction and authentication implementations follow the documented behavior of the underlying libraries. [Spring Security 7.1 session management](https://docs.spring.io/spring-security/reference/7.1/servlet/authentication/session-management.html), [MySQL InnoDB transaction isolation](https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html).
