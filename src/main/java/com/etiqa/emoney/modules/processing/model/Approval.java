package com.etiqa.emoney.modules.processing.model;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "approvals")
public class Approval {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private UserAccount reviewer;

    private Instant createdAt;

    protected Approval() {
    }

    public Approval(PayoutRequest payout, UserAccount reviewer) {
        this.payout = payout;
        this.reviewer = reviewer;
        this.createdAt = Instant.now();
    }

    public UserAccount getReviewer() { return reviewer; }
    public Instant getCreatedAt() { return createdAt; }
}
