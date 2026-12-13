package com.etiqa.emoney.modules.compliance.model;

import com.etiqa.emoney.common.References;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "compliance_reports")
public class ComplianceReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private UserAccount reviewer;

    private String reference;

    @Enumerated(EnumType.STRING)
    private ScreeningOutcome outcome;

    private String reasons;

    @Column(precision = 16, scale = 2)
    private BigDecimal dailyTotal;

    @Column(precision = 16, scale = 2)
    private BigDecimal monthlyTotal;

    @Column(precision = 15, scale = 2)
    private BigDecimal dailyLimit;

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyLimit;

    private Instant createdAt;

    protected ComplianceReport() {
    }

    public ComplianceReport(PayoutRequest payout, UserAccount reviewer, ScreeningOutcome outcome, String reasons,
                            BigDecimal dailyTotal, BigDecimal monthlyTotal, BigDecimal dailyLimit,
                            BigDecimal monthlyLimit, Instant screenedAt) {
        this.payout = payout;
        this.reviewer = reviewer;
        this.reference = References.next("CR");
        this.outcome = outcome;
        this.reasons = reasons;
        this.dailyTotal = dailyTotal;
        this.monthlyTotal = monthlyTotal;
        this.dailyLimit = dailyLimit;
        this.monthlyLimit = monthlyLimit;
        this.createdAt = screenedAt;
    }

    public PayoutRequest getPayout() { return payout; }
    public UserAccount getReviewer() { return reviewer; }
    public String getReference() { return reference; }
    public ScreeningOutcome getOutcome() { return outcome; }
    public String getReasons() { return reasons; }
    public BigDecimal getDailyTotal() { return dailyTotal; }
    public BigDecimal getMonthlyTotal() { return monthlyTotal; }
    public BigDecimal getDailyLimit() { return dailyLimit; }
    public BigDecimal getMonthlyLimit() { return monthlyLimit; }
    public Instant getCreatedAt() { return createdAt; }
}
