package com.etiqa.emoney.modules.payout.repository;

import com.etiqa.emoney.modules.payout.model.SupportingDocument;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends JpaRepository<SupportingDocument, Long> {
    Optional<SupportingDocument> findByPayoutId(long payoutId);
    boolean existsByPayoutId(long payoutId);

    @Query("select document.filename from SupportingDocument document where document.payout.id = :payoutId")
    Optional<String> findFilename(long payoutId);
}
