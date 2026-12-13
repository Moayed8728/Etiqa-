package com.etiqa.emoney.modules.payout.model;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "insurance_policies")
public class InsurancePolicy {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;

    private String policyNumber;
    private String name;
    private boolean active;
    private Instant createdAt;

    protected InsurancePolicy() {
    }

    public InsurancePolicy(UserAccount customer, String policyNumber, String name, boolean active) {
        this.customer = customer;
        this.policyNumber = policyNumber;
        this.name = name;
        this.active = active;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public UserAccount getCustomer() { return customer; }
    public String getPolicyNumber() { return policyNumber; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
}
