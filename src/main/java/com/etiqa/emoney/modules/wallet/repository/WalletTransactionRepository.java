package com.etiqa.emoney.modules.wallet.repository;

import com.etiqa.emoney.modules.wallet.model.WalletTransaction;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Optional<WalletTransaction> findByPayoutId(long payoutId);

    @EntityGraph(attributePaths = "payout")
    List<WalletTransaction> findByWalletCustomerIdOrderByCreatedAtDescIdDesc(long customerId);

    @EntityGraph(attributePaths = "payout")
    Optional<WalletTransaction> findByReferenceAndWalletCustomerId(String reference, long customerId);
}
