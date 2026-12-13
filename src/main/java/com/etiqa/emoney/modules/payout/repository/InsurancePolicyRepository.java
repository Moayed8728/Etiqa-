package com.etiqa.emoney.modules.payout.repository;

import com.etiqa.emoney.modules.payout.model.InsurancePolicy;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InsurancePolicyRepository extends JpaRepository<InsurancePolicy, Long> {
    List<InsurancePolicy> findByCustomerIdAndActiveTrueOrderByPolicyNumber(long customerId);
    Optional<InsurancePolicy> findByIdAndCustomerIdAndActiveTrue(long id, long customerId);
}
