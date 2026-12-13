package com.etiqa.emoney.modules.payout.model;

import com.etiqa.emoney.common.References;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payout_requests")
public class PayoutRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id")
    private InsurancePolicy policy;

    @Enumerated(EnumType.STRING)
    @Column(name = "payout_type")
    private PayoutType type;

    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    private String externalReference;
    private String details;

    @Enumerated(EnumType.STRING)
    private PayoutStatus status;

    private String paymentReference;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    protected PayoutRequest() {
    }

    public PayoutRequest(UserAccount customer, InsurancePolicy policy, PayoutType type,
                         BigDecimal amount, String externalReference, String details) {
        this.reference = References.next("PO");
        this.customer = customer;
        this.policy = policy;
        this.type = type;
        this.amount = amount;
        this.externalReference = externalReference;
        this.details = details;
        this.status = PayoutStatus.SUBMITTED;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void transitionTo(PayoutStatus next) {
        boolean allowed = switch (status) {
            case SUBMITTED -> next == PayoutStatus.VERIFIED || next == PayoutStatus.REJECTED;
            case VERIFIED -> next == PayoutStatus.APPROVED || next == PayoutStatus.HIGH_RISK;
            case APPROVED -> next == PayoutStatus.PROCESSING;
            default -> false;
        };
        if (!allowed) {
            throw new WorkflowException("This request can no longer move to " + next.getLabel() + ".");
        }
        status = next;
        updatedAt = Instant.now();
    }

    public void complete(String confirmedPaymentReference) {
        if (status != PayoutStatus.PROCESSING || confirmedPaymentReference == null || confirmedPaymentReference.isBlank()) {
            throw new WorkflowException("A processing confirmation is required before completion.");
        }
        status = PayoutStatus.COMPLETED;
        paymentReference = confirmedPaymentReference;
        completedAt = Instant.now();
        updatedAt = completedAt;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public UserAccount getCustomer() { return customer; }
    public InsurancePolicy getPolicy() { return policy; }
    public PayoutType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getExternalReference() { return externalReference; }
    public String getDetails() { return details; }
    public PayoutStatus getStatus() { return status; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
