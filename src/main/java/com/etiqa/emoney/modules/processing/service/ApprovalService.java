package com.etiqa.emoney.modules.processing.service;

import com.etiqa.emoney.common.AuditEvent;
import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.exception.NotFoundException;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.service.ComplianceService;
import com.etiqa.emoney.modules.payout.model.*;
import com.etiqa.emoney.modules.payout.repository.DocumentRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutHistoryRepository;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import com.etiqa.emoney.modules.processing.model.Approval;
import com.etiqa.emoney.modules.processing.repository.ApprovalRepository;
import com.etiqa.emoney.modules.wallet.service.WalletService;
import java.time.Instant;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@PreAuthorize("hasRole('FINANCE') and #reviewerId == principal.id()")
public class ApprovalService {
    private final PayoutRepository payouts;
    private final DocumentRepository documents;
    private final PayoutHistoryRepository history;
    private final ApprovalRepository approvals;
    private final AuditRepository audit;
    private final UserAccountRepository users;
    private final ComplianceService compliance;
    private final LocalPayoutProcessor processor;
    private final WalletService wallets;

    public ApprovalService(PayoutRepository payouts, DocumentRepository documents, PayoutHistoryRepository history,
                           ApprovalRepository approvals, AuditRepository audit, UserAccountRepository users,
                           ComplianceService compliance, LocalPayoutProcessor processor, WalletService wallets) {
        this.payouts = payouts;
        this.documents = documents;
        this.history = history;
        this.approvals = approvals;
        this.audit = audit;
        this.users = users;
        this.compliance = compliance;
        this.processor = processor;
        this.wallets = wallets;
    }

    @Transactional
    public void verify(String reference, long reviewerId, boolean reviewed) {
        PayoutRequest payout = locked(reference);
        if (!reviewed) {
            throw new WorkflowException("Confirm that you reviewed the request and its evidence.");
        }
        checkEligibility(payout);
        update(payout, PayoutStatus.VERIFIED, "Claims / Finance verified the request details.");
        audit.save(new AuditEvent(payout, users.getReferenceById(reviewerId), "ELIGIBILITY_VERIFIED",
                "Phase 1 checks and staff review recorded."));
    }

    @Transactional
    public void reject(String reference, long reviewerId, String reason) {
        if (reason.isBlank() || reason.strip().length() > 300) {
            throw new WorkflowException("Enter a rejection reason of 1 to 300 characters.");
        }
        PayoutRequest payout = locked(reference);
        update(payout, PayoutStatus.REJECTED, "Claims / Finance rejected the request. " + reason.strip());
        audit.save(new AuditEvent(payout, users.getReferenceById(reviewerId), "ELIGIBILITY_REJECTED", reason.strip()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ScreeningOutcome approve(String reference, long reviewerId) {
        PayoutRequest payout = locked(reference);
        if (payout.getStatus() != PayoutStatus.VERIFIED) {
            throw new WorkflowException("Only verified requests awaiting approval can be approved.");
        }
        checkEligibility(payout);
        UserAccount reviewer = users.getReferenceById(reviewerId);
        // Serialize per customer so simultaneous requests see the latest settled daily and monthly totals.
        UserAccount customer = users.lockById(payout.getCustomer().getId()).orElseThrow(NotFoundException::new);
        var result = compliance.screen(payout, customer, reviewer, Instant.now());
        if (result.getOutcome() == ScreeningOutcome.HIGH_RISK) {
            update(payout, PayoutStatus.HIGH_RISK, "The request was stopped during compliance screening.");
            return result.getOutcome();
        }

        approvals.save(new Approval(payout, reviewer));
        update(payout, PayoutStatus.APPROVED, "Claims / Finance approved the payout after compliance cleared it.");
        audit.save(new AuditEvent(payout, reviewer, "APPROVED", "Claims / Finance authorized the payout."));
        update(payout, PayoutStatus.PROCESSING, "Local payout execution was initiated.");
        payout.complete(processor.confirm(payout));
        var credit = wallets.creditCompletedPayout(payout, reviewer);
        history.save(new PayoutStatusEvent(payout,
                "Your payout was credited to your eMoney wallet. Transaction " + credit.getReference() + "."));
        return result.getOutcome();
    }

    @Transactional
    public void recordSettlementFailure(String reference, long reviewerId) {
        PayoutRequest payout = locked(reference);
        audit.save(new AuditEvent(payout, users.getReferenceById(reviewerId), "SETTLEMENT_FAILED",
                "The approval attempt failed to commit. Review the request and check the server log before retrying."));
    }

    private PayoutRequest locked(String reference) {
        return payouts.lockByReference(reference).orElseThrow(NotFoundException::new);
    }

    private void checkEligibility(PayoutRequest payout) {
        if (!payout.getPolicy().isActive()
                || !payout.getPolicy().getCustomer().getId().equals(payout.getCustomer().getId())) {
            throw new WorkflowException("The policy is no longer eligible for this request.");
        }
        if (payout.getType() == PayoutType.CLAIM && !documents.existsByPayoutId(payout.getId())) {
            throw new WorkflowException("The claim is missing supporting evidence.");
        }
    }

    private void update(PayoutRequest payout, PayoutStatus status, String message) {
        payout.transitionTo(status);
        history.save(new PayoutStatusEvent(payout, message));
    }
}
