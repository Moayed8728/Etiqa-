package com.etiqa.emoney.modules.wallet.model;

import com.etiqa.emoney.common.References;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallet_transactions")
public class WalletTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payout_id")
    private PayoutRequest payout;

    private String reference;

    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(precision = 15, scale = 2)
    private BigDecimal balanceAfter;

    private Instant createdAt;

    protected WalletTransaction() {
    }

    public WalletTransaction(Wallet wallet, PayoutRequest payout) {
        this.wallet = wallet;
        this.payout = payout;
        this.reference = References.next("WT");
        this.amount = payout.getAmount();
        this.balanceAfter = wallet.getBalance();
        this.createdAt = Instant.now();
    }

    public PayoutRequest getPayout() { return payout; }
    public String getReference() { return reference; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public Instant getCreatedAt() { return createdAt; }
}
