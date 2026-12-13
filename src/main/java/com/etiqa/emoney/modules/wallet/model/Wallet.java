package com.etiqa.emoney.modules.wallet.model;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallets")
public class Wallet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;

    @Column(precision = 15, scale = 2)
    private BigDecimal balance;

    private Instant createdAt;
    private Instant updatedAt;

    protected Wallet() {
    }

    public Wallet(UserAccount customer) {
        this.customer = customer;
        this.balance = new BigDecimal("0.00");
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void credit(BigDecimal amount) {
        balance = balance.add(amount);
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public BigDecimal getBalance() { return balance; }
    public Instant getUpdatedAt() { return updatedAt; }
}
