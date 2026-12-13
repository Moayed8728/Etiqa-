package com.etiqa.emoney.modules.payout.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payout_status_history")
public class PayoutStatusEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    @Enumerated(EnumType.STRING)
    private PayoutStatus status;

    private String message;
    private Instant createdAt;

    protected PayoutStatusEvent() {
    }

    public PayoutStatusEvent(PayoutRequest payout, String message) {
        this.payout = payout;
        this.status = payout.getStatus();
        this.message = message;
        this.createdAt = Instant.now();
    }

    public PayoutStatus getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
