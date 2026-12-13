package com.etiqa.emoney.modules.compliance.model;

import com.etiqa.emoney.modules.authentication.model.UserAccount;
import jakarta.persistence.*;

@Entity
@Table(name = "demo_sanctions")
public class DemoSanction {
    @Id
    private Long customerId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;

    protected DemoSanction() {
    }

    public DemoSanction(UserAccount customer) {
        this.customer = customer;
    }
}
