package com.etiqa.emoney.config;

import com.etiqa.emoney.common.AuditEvent;
import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.modules.authentication.model.Role;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.modules.compliance.model.DemoSanction;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.repository.SanctionRepository;
import com.etiqa.emoney.modules.compliance.service.ComplianceService;
import com.etiqa.emoney.modules.payout.model.*;
import com.etiqa.emoney.modules.payout.repository.InsurancePolicyRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutHistoryRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import com.etiqa.emoney.modules.processing.model.Approval;
import com.etiqa.emoney.modules.processing.repository.ApprovalRepository;
import com.etiqa.emoney.modules.processing.service.LocalPayoutProcessor;
import com.etiqa.emoney.modules.wallet.model.Wallet;
import com.etiqa.emoney.modules.wallet.repository.WalletRepository;
import com.etiqa.emoney.modules.wallet.service.WalletService;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoData implements ApplicationRunner {
    private final UserAccountRepository accounts;
    private final InsurancePolicyRepository policies;
    private final PayoutRepository payouts;
    private final PayoutHistoryRepository history;
    private final WalletRepository wallets;
    private final ApprovalRepository approvals;
    private final SanctionRepository sanctions;
    private final ComplianceService compliance;
    private final WalletService walletService;
    private final LocalPayoutProcessor processor;
    private final AuditRepository audit;
    private final PasswordEncoder passwords;

    public DemoData(UserAccountRepository accounts, InsurancePolicyRepository policies, PayoutRepository payouts,
                    PayoutHistoryRepository history, WalletRepository wallets, ApprovalRepository approvals,
                    SanctionRepository sanctions, ComplianceService compliance, WalletService walletService,
                    LocalPayoutProcessor processor, AuditRepository audit, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.policies = policies;
        this.payouts = payouts;
        this.history = history;
        this.wallets = wallets;
        this.approvals = approvals;
        this.sanctions = sanctions;
        this.compliance = compliance;
        this.walletService = walletService;
        this.processor = processor;
        this.audit = audit;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (accounts.findByUsername("alyssa").isPresent()) {
            return;
        }
        UserAccount alyssa = user("alyssa", "Alyssa Tan", Role.CUSTOMER);
        UserAccount imran = user("imran", "Imran Hakim", Role.CUSTOMER);
        UserAccount finance = user("finance", "Nadia Lim", Role.FINANCE);
        var family = policies.save(new InsurancePolicy(alyssa, "TKF-104582", "Family Takaful", true));
        var motor = policies.save(new InsurancePolicy(alyssa, "MTR-208416", "Motor Protection", true));
        var home = policies.save(new InsurancePolicy(imran, "HME-316740", "Home Protection", true));

        // Demo identities are fictitious. Imran is the local watchlist fixture.
        sanctions.save(new DemoSanction(imran));
        sample(alyssa, motor, "186.50", "DEMO-REF-102", "Motor policy adjustment");
        PayoutRequest settled = sample(alyssa, family, "2480.00", "DEMO-REF-101", "Family policy adjustment");
        step(settled, PayoutStatus.VERIFIED, "Claims / Finance verified the request details.");
        var result = compliance.screen(settled, alyssa, finance, Instant.now());
        if (result.getOutcome() == ScreeningOutcome.COMPLIANT) {
            approvals.save(new Approval(settled, finance));
            step(settled, PayoutStatus.APPROVED, "Claims / Finance authorized the payout.");
            step(settled, PayoutStatus.PROCESSING, "Local payout execution was initiated.");
            settled.complete(processor.confirm(settled));
            var transaction = walletService.creditCompletedPayout(settled, finance);
            history.save(new PayoutStatusEvent(settled,
                    "Your payout was credited to your eMoney wallet. Transaction " + transaction.getReference() + "."));
        } else {
            step(settled, PayoutStatus.HIGH_RISK, "The request was stopped during compliance screening.");
        }

        PayoutRequest flagged = sample(imran, home, "180.00", "DEMO-RISK-101", "Home policy adjustment");
        step(flagged, PayoutStatus.VERIFIED, "Claims / Finance verified the request details.");
        compliance.screen(flagged, imran, finance, Instant.now());
        step(flagged, PayoutStatus.HIGH_RISK, "The request was stopped during compliance screening.");
        sample(imran, home, "75.00", "DEMO-RISK-102", "Unscreened demo request");
    }

    private UserAccount user(String username, String name, Role role) {
        UserAccount account = accounts.save(new UserAccount(username, username + "@demo.example", name,
                passwords.encode("EtiqaDemo!26"), role));
        if (role == Role.CUSTOMER) {
            wallets.save(new Wallet(account));
        }
        return account;
    }

    private PayoutRequest sample(UserAccount customer, InsurancePolicy policy, String amount, String reference,
                                 String details) {
        var payout = payouts.save(new PayoutRequest(customer, policy, PayoutType.REFUND,
                new BigDecimal(amount), reference, details));
        history.save(new PayoutStatusEvent(payout, "Your payout request was received and is awaiting review."));
        audit.save(new AuditEvent(payout, customer, "SUBMITTED", "Fictional demonstration request."));
        return payout;
    }

    private void step(PayoutRequest payout, PayoutStatus status, String message) {
        payout.transitionTo(status);
        history.save(new PayoutStatusEvent(payout, message));
    }
}
