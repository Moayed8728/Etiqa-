# Phase 1 implementation progress

The prototype runs through all five modules. A customer signs in with a one-time code, submits a payout, and tracks its status. Claims / Finance reviews eligibility and initiates screening. Passing requests complete through a local execution adapter and post an atomic wallet credit. High-risk requests stop before approval or credit. Payment notices appear in the customer workspace.

## Verified use-case coverage

| Category | Count | Verified outcome |
|---|---:|---|
| Functional use cases | 4 of 12 complete (33.3%) | UC001, UC002, UC003 and UC004 |
| Security use cases | 0 of 4 complete (0%) | SU001 works with simulated delivery. SU003 and SU004 have working subsets. SU002 remains open. |
| Fully completed functional and security cases | 4 of 16 (25%) | Simulated integration and partial coverage do not count as completion. |
| Phase 1 priority cases exercised | 8 of 16 functional and security cases (50%) | Four complete, UC007 partial, and UC010, UC011 and SU001 with simulated integrations. |
| Misuse-case mitigations | Controls exercised for 4 of 4 threats | All four retain Phase 2 work. The count measures mitigations present, rather than threats eliminated. |

The full case-by-case status and its supporting code and tests are in the [traceability matrix](REQUIREMENTS_TRACEABILITY.md). The original SRS includes other integrations, branches and service targets. The assessment rubric and separate Week 7 and Week 9 labs were unavailable, so the assessment mapping uses the supplied brief, proposal and available course material.

## Progress by module

| Module | Working in this build | Next work |
|---|---|---|
| M1 · User Access & Authentication | Credential validation, role routing, session rotation, logout, rate limiting, and local one-time code challenges | Registered email delivery, high-value payout step-up and broader security monitoring |
| M2 · Payout Submission & Tracking | Three payout types, ownership checks, evidence upload and download, validation, generated reference and tracked status | Signature checks against trusted issuers and evidence scanning |
| M3 · Wallet & Fund Management | Current balance, payout ledger, transaction details, idempotent credit and MySQL locks | Withdrawal and reinvestment debits, mixed concurrent flows and expanded error handling |
| M4 · Payout Validation & Processing | Manual eligibility with basic checks, explicit approval, reviewed evidence and status history, rollback and failure audit | Complete policy eligibility, failure retries and real execution and notification integrations |
| M5 · Compliance & Financial Reconciliation | Rule-based screening, calendar-day and monthly totals, fictional sanctions and account check, blocked high-risk requests and report history | Authoritative data, rolling suspicious-activity alerts and reconciliation |

## Test evidence

| Run | Results |
|---|---|
| Maven Wrapper verification with H2 | 13 passed. The two InnoDB concurrency tests were skipped. |
| Maven Wrapper verification with MySQL 8.4.5 | 15 passed, zero failures and zero skips. |
| Packaged application exercised in Edge against MySQL | Credential and MFA sign-in, real multipart upload and authorized download, eligibility review, approval confirmation, compliance report, wallet credit, responsive navigation at 390 px and logout. A file above 2 MB produced the upload-limit page and HTTP 413. |

The MySQL suite verifies one credit under simultaneous approval of the same payout, serialization of different requests against a shared daily limit, and rollback if the wallet write cannot proceed. MockMvc exercises role restrictions, CSRF, another customer's payout, evidence and wallet records, invalid submissions, invalid states and high-risk blocks. Mockito tests screening boundaries and Malaysia calendar windows. Maven creates per-suite results in `target/surefire-reports/` each time the suite runs. The browser check used a fictional claim and measured the matching RM 325.40 change in the wallet.

## Remaining verification

The classroom build uses a local mailbox log, a fictional compliance database, illustrative limits, a simulated wallet payment handoff and in-app notices. Formal SRS timing targets, external systems, regulatory assessment and deployment conditions remain unverified. Reconciliation, native mobile delivery, withdrawal and reinvestment remain outside the demonstrated scope. See the [next-phase sequence](NEXT_PHASE.md).
