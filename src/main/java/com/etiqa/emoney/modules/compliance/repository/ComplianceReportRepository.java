package com.etiqa.emoney.modules.compliance.repository;

import com.etiqa.emoney.modules.compliance.model.ComplianceReport;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComplianceReportRepository extends JpaRepository<ComplianceReport, Long> {
    @EntityGraph(attributePaths = {"payout", "payout.customer", "reviewer"})
    List<ComplianceReport> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"payout", "payout.customer", "reviewer"})
    Optional<ComplianceReport> findByPayoutReference(String reference);
}
