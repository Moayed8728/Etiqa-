# Lecturer demonstration

Follow the [Windows setup in the README](../README.md), with demo mode enabled. The first start initializes the schema and seeds fictional users, policies, queued requests, a completed credit under the default limits, and screening reports.

| Username | Password | View |
|---|---|---|
| `alyssa` | `EtiqaDemo!26` | Customer dashboard |
| `finance` | `EtiqaDemo!26` | Claims / Finance workspace |
| `imran` | `EtiqaDemo!26` | Sanctions fixture customer |

Open `http://127.0.0.1:8080/login`, or use the port printed at startup if your launcher sets a different one. Read each six-digit code from the `[LOCAL DEMO MAILBOX]` entry for the selected username's `@demo.example` email. Use the newest code within five minutes.

## Recording plan for the 10–15 minute progress video

Aim for **13 minutes 15 seconds**. Each member narrates and operates two module views. Prepare separate browser profiles for Alyssa, Finance, and Imran so their sessions stay separate. Start with Alyssa signed out and the Finance and Imran profiles ready. Keep the [sample evidence PDF](demo-claim-evidence.pdf) and [architecture diagrams](ARCHITECTURE.md) open. Use one claim throughout the recording and pass its generated `PO-…` reference between speakers.

| Video time | Speaker and modules | Show on screen |
|---|---|---|
| 0:00–1:20 | Group introduction | Name all five modules. Use the MVC diagram to trace a browser request through Spring Security, a Spring MVC controller, the service, and a JPA repository to MySQL. Point out where the controller populates the model for the Thymeleaf view and how Bootstrap styles the pages. |
| 1:20–3:30 | Saleh Nabil · **M1 and M2** | Sign in as Alyssa with a fresh verification code. Open **New payout request**, submit the sample **RM 325.40** claim, and show **Submitted** and the generated reference. |
| 3:30–5:40 | Omar Elnamla · **M2 and M4** | Search Alyssa's **Payout requests** for the claim and open its timeline. Switch to Finance, find the same claim in **Payout processing**, download its evidence, and select **Verify eligibility**. Show **Verified**. |
| 5:40–7:55 | Omar Qaid · **M4 and M5** | Open the verified claim in **Compliance → Awaiting screening**. Follow **View payout review**, use **Screen and approve**, and confirm. Follow the resulting compliance report link and show the **Compliant** result and recorded checks. |
| 7:55–10:15 | Garrah Thabit · **M5 and M3** | Filter **Screening history** for **High risk** and open Imran's report for seeded request **DEMO-RISK-101**. Explain how the fictional sanctions match stopped the payout. Switch to Imran's profile and open **eMoney wallet** to show the balance and empty ledger for that fixture. |
| 10:15–12:30 | Moayed Mohamed Saleh · **M3 and M1** | Return to Alyssa. Open the new wallet credit, show the **RM 325.40** ledger entry and its link to the completed payout. Sign out, then try to reopen the wallet and show that access redirects to sign-in. |
| 12:30–13:15 | Wrap-up | Use the [state diagram](ARCHITECTURE.md#approve-and-settle) to connect the saved request, screening report, local payment confirmation, wallet entry, and customer status update. Identify the demo mailbox, screening fixtures, and payment confirmation as local simulations. |

## Detailed steps for rehearsal

## M1 · Saleh Nabil · User Access & Authentication

1. Sign in as Alyssa with an incorrect password and show the error.
2. Enter the right password. Before verifying, try opening `/dashboard` in another tab. It redirects to sign-in because the session is still pending.
3. Return to verification and enter the matching code. Show the Customer overview.
4. Try `/processing` while signed in as Alyssa. Show Access denied. Use the second browser profile and sign in as Finance to show role-specific routing and retain the customer session.

Explain BCrypt, the difference between a pending challenge and an authenticated session, and how logout clears the session.

## M2 · Omar Elnamla · Payout Submission & Tracking

1. In Alyssa's tab, open **New payout request**.
2. Choose **Family Takaful · TKF-104582**, type **Claim**, enter **RM 325.40**, reference **DEMO-CLAIM-001**, and note **Fictional paperwork for the lecturer demonstration**. Attach [the sample evidence PDF](demo-claim-evidence.pdf). Change the claim reference if you want to distinguish this run.
3. Submit and show the confirmation, generated `PO-…` reference, Submitted status and timeline. In **Payout requests**, search by the reference entered in the form.
4. Copy the payout URL. Open it as Imran in a different browser session and show that the record cannot be retrieved.

Explain the selected policy constraint, the type-specific validation, and why evidence can only be downloaded from an authenticated route. Pass the reference to the Finance reviewer.

## M4 · Omar Qaid · Payout Validation & Processing

1. As Finance, find the claim under **Payout processing**. Open it and download the supporting PDF.
2. Show the policy, amount and source reference. Tick the evidence review confirmation and select **Verify eligibility**.
3. Show Verified and the staff audit trail. Let M5 show the queued screening entry before completing the approval operation.
4. Select **Screen and approve**, read the confirmation and confirm. With the default limits, the clear request completes with separate Approved, Processing and Completed events. Show the reviewer and local payment reference.

Explain how the approval signal invokes screening and why payment confirmation precedes the wallet update.

## M5 · Garrah Thabit · Compliance & Financial Reconciliation

1. Open **Compliance** before approval and show the verified claim in **Awaiting screening**. Open the entry to see its pending report.
2. After M4 approves, show the compliant report, its unique reference, verified daily and monthly totals and assessment findings.
3. Open the pending Imran refund **DEMO-RISK-102** in **Payout processing**, verify it, then select **Screen and approve**. It should become **High risk**, with no approval or wallet transaction. If the seeded request was screened earlier, submit a new fictional refund as Imran and repeat.
4. Show the report's fictional sanctions match and the **High risk** filter in **Screening history**.

Explain that the app uses a local sanctions fixture and illustrative thresholds. The customer will see that screening stopped the request, and Finance can view the internal report.

## M3 · Moayed Mohamed Saleh · Wallet & Fund Management

1. Return to Alyssa and refresh the claim detail. Show the payment notice and the Completed timeline.
2. Open **eMoney wallet**. The balance should have increased by **RM 325.40**. Find the matching transaction and show its `WT-…` reference, amount, balance after credit and link back to the payout.
3. Show the previously seeded transaction or the new one as an example in the ledger. In Finance, the completed request has a decision record and no approval button.

Explain the MySQL wallet lock, the unique payout reference on the ledger entry, and the rollback rule when settlement fails.
