package com.etiqa.emoney.modules.payout.repository;

import com.etiqa.emoney.modules.payout.model.PayoutStatusEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PayoutHistoryRepository extends JpaRepository<PayoutStatusEvent, Long> {
    List<PayoutStatusEvent> findByPayoutIdOrderByIdAsc(long payoutId);
}
