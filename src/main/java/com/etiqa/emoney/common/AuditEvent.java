package com.etiqa.emoney.common;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id")
    private UserAccount actor;

    private String action;
    private String message;
    private Instant createdAt;

    protected AuditEvent() {
    }

    public AuditEvent(PayoutRequest payout, UserAccount actor, String action, String message) {
        this.payout = payout;
        this.actor = actor;
        this.action = action;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public String getAction() { return action; }
    public String getMessage() { return message; }
    public UserAccount getActor() { return actor; }
    public Instant getCreatedAt() { return createdAt; }
}
