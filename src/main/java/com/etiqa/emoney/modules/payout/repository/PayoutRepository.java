package com.etiqa.emoney.modules.payout.repository;

import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface PayoutRepository extends JpaRepository<PayoutRequest, Long> {
    List<PayoutRequest> findByCustomerIdOrderByCreatedAtDescIdDesc(long customerId);

    @EntityGraph(attributePaths = "policy")
    Optional<PayoutRequest> findByReferenceAndCustomerId(String reference, long customerId);

    @EntityGraph(attributePaths = {"customer", "policy"})
    Optional<PayoutRequest> findByReference(String reference);

    @EntityGraph(attributePaths = "customer")
    List<PayoutRequest> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = "customer")
    List<PayoutRequest> findByStatusOrderByCreatedAtDescIdDesc(PayoutStatus status);

    long countByStatusIn(Collection<PayoutStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payout from PayoutRequest payout where payout.reference = :reference")
    Optional<PayoutRequest> lockByReference(String reference);

    @Query("""
            select sum(payout.amount) from PayoutRequest payout
            where payout.customer.id = :customerId and payout.status = :status
              and payout.completedAt >= :start and payout.completedAt < :end
            """)
    Optional<BigDecimal> sumCompleted(long customerId, PayoutStatus status, Instant start, Instant end);
}
