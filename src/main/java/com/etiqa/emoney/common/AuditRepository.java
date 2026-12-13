package com.etiqa.emoney.common;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditRepository extends JpaRepository<AuditEvent, Long> {
    @EntityGraph(attributePaths = "actor")
    List<AuditEvent> findByPayoutIdOrderByIdDesc(long payoutId);
}
