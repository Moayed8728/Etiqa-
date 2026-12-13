package com.etiqa.emoney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.compliance.model.ComplianceReport;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.repository.ComplianceReportRepository;
import com.etiqa.emoney.modules.compliance.repository.SanctionRepository;
import com.etiqa.emoney.modules.compliance.service.ComplianceService;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ComplianceRulesTest {
    private static final Instant NOW = Instant.parse("2026-12-04T02:00:00Z");
    private static final Instant START_DAY = Instant.parse("2026-12-03T16:00:00Z");
    private static final Instant START_MONTH = Instant.parse("2026-11-30T16:00:00Z");
    private static final Instant NEXT_DAY = Instant.parse("2026-12-04T16:00:00Z");
    private static final Instant NEXT_MONTH = Instant.parse("2026-12-31T16:00:00Z");

    @Mock private PayoutRepository payouts;
    @Mock private ComplianceReportRepository reports;
    @Mock private SanctionRepository sanctions;
    @Mock private AuditRepository audit;
    @Mock private PayoutRequest payout;
    @Mock private UserAccount customer;
    @Mock private UserAccount reviewer;

    private ComplianceService compliance;

    @BeforeEach
    void setUp() {
        compliance = new ComplianceService(payouts, reports, sanctions, audit,
                new BigDecimal("100.00"), new BigDecimal("400.00"));
        when(reports.save(any(ComplianceReport.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(customer.getId()).thenReturn(9L);
        when(customer.isActive()).thenReturn(true);
        when(payout.getAmount()).thenReturn(new BigDecimal("25.00"));
    }

    @Test
    void amountsExactlyAtBothLimitsPass() {
        when(payouts.sumCompleted(9L, PayoutStatus.COMPLETED, START_DAY, NEXT_DAY))
                .thenReturn(Optional.of(new BigDecimal("75.00")));
        when(payouts.sumCompleted(9L, PayoutStatus.COMPLETED, START_MONTH, NEXT_MONTH))
                .thenReturn(Optional.of(new BigDecimal("375.00")));
        var report = compliance.screen(payout, customer, reviewer, NOW);
        assertThat(report.getOutcome()).isEqualTo(ScreeningOutcome.COMPLIANT);
        assertThat(report.getDailyTotal()).isEqualByComparingTo("100.00");
        assertThat(report.getMonthlyTotal()).isEqualByComparingTo("400.00");
    }

    @Test
    void monthlyLimitAndInactiveAccountAreReportedEvenWhenDailyLimitPasses() {
        when(payouts.sumCompleted(9L, PayoutStatus.COMPLETED, START_DAY, NEXT_DAY))
                .thenReturn(Optional.empty());
        when(payouts.sumCompleted(9L, PayoutStatus.COMPLETED, START_MONTH, NEXT_MONTH))
                .thenReturn(Optional.of(new BigDecimal("375.01")));
        when(customer.isActive()).thenReturn(false);
        var report = compliance.screen(payout, customer, reviewer, NOW);
        assertThat(report.getOutcome()).isEqualTo(ScreeningOutcome.HIGH_RISK);
        assertThat(report.getReasons()).contains("monthly payout limit", "inactive").doesNotContain("daily payout limit");
        verify(audit).save(any());
    }
}
