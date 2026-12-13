package com.etiqa.emoney.modules.processing.repository;

import com.etiqa.emoney.modules.processing.model.Approval;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ApprovalRepository extends JpaRepository<Approval, Long> {
    @EntityGraph(attributePaths = "reviewer")
    Optional<Approval> findByPayoutId(long payoutId);
}
