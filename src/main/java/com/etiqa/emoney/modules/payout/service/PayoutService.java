package com.etiqa.emoney.modules.payout.service;

import com.etiqa.emoney.common.AuditEvent;
import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.exception.NotFoundException;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.repository.UserAccountRepository;
import com.etiqa.emoney.modules.payout.dto.PayoutDetail;
import com.etiqa.emoney.modules.payout.dto.PayoutForm;
import com.etiqa.emoney.modules.payout.model.*;
import com.etiqa.emoney.modules.payout.repository.*;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PayoutService {
    private final PayoutRepository payouts;
    private final InsurancePolicyRepository policies;
    private final DocumentRepository documents;
    private final PayoutHistoryRepository history;
    private final AuditRepository audit;
    private final UserAccountRepository accounts;
    private final EvidenceService evidence;

    public PayoutService(PayoutRepository payouts, InsurancePolicyRepository policies, DocumentRepository documents,
                         PayoutHistoryRepository history, AuditRepository audit, UserAccountRepository accounts,
                         EvidenceService evidence) {
        this.payouts = payouts;
        this.policies = policies;
        this.documents = documents;
        this.history = history;
        this.audit = audit;
        this.accounts = accounts;
        this.evidence = evidence;
    }

    @Transactional
    @PreAuthorize("hasRole('CUSTOMER') and #customerId == principal.id()")
    public String submit(long customerId, PayoutForm form) {
        InsurancePolicy policy = policies.findByIdAndCustomerIdAndActiveTrue(form.policyId(), customerId)
                .orElseThrow(() -> new WorkflowException("Select an eligible policy from your own account."));
        boolean hasEvidence = form.evidence() != null && !form.evidence().isEmpty();
        if (form.type() == PayoutType.CLAIM && !hasEvidence) {
            throw new WorkflowException("Attach a supporting document for a claim.");
        }
        if (form.type() == PayoutType.REWARD && !Boolean.TRUE.equals(form.rewardConfirmed())) {
            throw new WorkflowException("Confirm your surplus or reward details before submitting.");
        }
        var customer = accounts.getReferenceById(customerId);
        var payout = new PayoutRequest(customer, policy, form.type(), form.amount(),
                form.externalReference().trim(), form.details().trim());
        SupportingDocument document = hasEvidence ? evidence.read(payout, form.evidence()) : null;

        payouts.save(payout);
        if (document != null) {
            documents.save(document);
        }
        history.save(new PayoutStatusEvent(payout, "Your payout request was received and is awaiting review."));
        audit.save(new AuditEvent(payout, customer, "SUBMITTED", "Customer submitted the request."));
        return payout.getReference();
    }

    public List<InsurancePolicy> eligiblePolicies(long customerId) {
        return policies.findByCustomerIdAndActiveTrueOrderByPolicyNumber(customerId);
    }

    public List<PayoutRequest> customerHistory(long customerId, PayoutStatus status, String query) {
        return payouts.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId).stream()
                .filter(payout -> status == null || payout.getStatus() == status)
                .filter(payout -> matches(payout, query))
                .toList();
    }

    public List<PayoutRequest> staffQueue(String view, String query) {
        List<PayoutRequest> entries = payouts.findAllByOrderByCreatedAtDescIdDesc();
        return entries.stream().filter(payout -> switch (view) {
                    case "all" -> true;
                    case "completed" -> payout.getStatus() == PayoutStatus.COMPLETED;
                    case "closed" -> payout.getStatus() == PayoutStatus.REJECTED
                            || payout.getStatus() == PayoutStatus.HIGH_RISK;
                    default -> payout.getStatus() == PayoutStatus.SUBMITTED
                            || payout.getStatus() == PayoutStatus.VERIFIED;
                })
                .filter(payout -> matches(payout, query)
                        || payout.getCustomer().getDisplayName().toLowerCase(Locale.ROOT)
                            .contains(query.strip().toLowerCase(Locale.ROOT)))
                .toList();
    }

    public PayoutDetail customerDetail(String reference, long customerId) {
        return detail(owned(reference, customerId));
    }

    public long countByStatus(PayoutStatus... statuses) {
        return payouts.countByStatusIn(List.of(statuses));
    }

    public PayoutDetail staffDetail(String reference) {
        return detail(payouts.findByReference(reference).orElseThrow(NotFoundException::new));
    }

    public SupportingDocument customerEvidence(String reference, long customerId) {
        return document(owned(reference, customerId));
    }

    public SupportingDocument staffEvidence(String reference) {
        return document(payouts.findByReference(reference).orElseThrow(NotFoundException::new));
    }

    private PayoutRequest owned(String reference, long customerId) {
        return payouts.findByReferenceAndCustomerId(reference, customerId).orElseThrow(NotFoundException::new);
    }

    private PayoutDetail detail(PayoutRequest payout) {
        return new PayoutDetail(payout, history.findByPayoutIdOrderByIdAsc(payout.getId()),
                documents.findFilename(payout.getId()).orElse(null));
    }

    private SupportingDocument document(PayoutRequest payout) {
        return documents.findByPayoutId(payout.getId()).orElseThrow(NotFoundException::new);
    }

    private boolean matches(PayoutRequest payout, String query) {
        String term = query.strip().toLowerCase(Locale.ROOT);
        return payout.getReference().toLowerCase(Locale.ROOT).contains(term)
                || payout.getExternalReference().toLowerCase(Locale.ROOT).contains(term)
                || payout.getType().getLabel().toLowerCase(Locale.ROOT).contains(term);
    }
}
