package com.etiqa.emoney.modules.compliance.repository;

import com.etiqa.emoney.modules.compliance.model.DemoSanction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SanctionRepository extends JpaRepository<DemoSanction, Long> {
}
