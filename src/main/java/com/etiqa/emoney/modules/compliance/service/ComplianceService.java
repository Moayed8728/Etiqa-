package com.etiqa.emoney.modules.compliance.service;

import com.etiqa.emoney.common.AuditEvent;
import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.common.Presentation;
import com.etiqa.emoney.exception.NotFoundException;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import com.etiqa.emoney.modules.compliance.model.ComplianceReport;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.repository.ComplianceReportRepository;
import com.etiqa.emoney.modules.compliance.repository.SanctionRepository;
import com.etiqa.emoney.modules.payout.model.PayoutRequest;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.repository.PayoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ComplianceService {
    private final PayoutRepository payouts;
    private final ComplianceReportRepository reports;
    private final SanctionRepository sanctions;
    private final AuditRepository audit;
    private final BigDecimal dailyLimit;
    private final BigDecimal monthlyLimit;

    public ComplianceService(PayoutRepository payouts, ComplianceReportRepository reports, SanctionRepository sanctions,
                             AuditRepository audit, @Value("${app.compliance.daily-limit}") BigDecimal dailyLimit,
                             @Value("${app.compliance.monthly-limit}") BigDecimal monthlyLimit) {
        if (dailyLimit.signum() <= 0 || monthlyLimit.compareTo(dailyLimit) < 0
                || dailyLimit.scale() > 2 || monthlyLimit.scale() > 2
                || monthlyLimit.compareTo(new BigDecimal("9999999999999.99")) > 0) {
            throw new IllegalArgumentException("Configure positive MYR compliance limits with daily <= monthly.");
        }
        this.payouts = payouts;
        this.reports = reports;
        this.sanctions = sanctions;
        this.audit = audit;
        this.dailyLimit = dailyLimit;
        this.monthlyLimit = monthlyLimit;
    }

    // Processing holds the customer lock until screening and settlement commit together.
    @Transactional(propagation = Propagation.MANDATORY)
    public ComplianceReport screen(PayoutRequest payout, UserAccount customer, UserAccount reviewer, Instant now) {
        LocalDate today = now.atZone(Presentation.MALAYSIA).toLocalDate();
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        BigDecimal daily = completed(customer.getId(), today, today.plusDays(1)).add(payout.getAmount());
        BigDecimal monthly = completed(customer.getId(), firstOfMonth, firstOfMonth.plusMonths(1))
                .add(payout.getAmount());
        List<String> reasons = new ArrayList<>();
        if (daily.compareTo(dailyLimit) > 0) {
            reasons.add("Exceeds the daily payout limit");
        }
        if (monthly.compareTo(monthlyLimit) > 0) {
            reasons.add("Exceeds the monthly payout limit");
        }
        if (sanctions.existsById(customer.getId())) {
            reasons.add("Matches the fictional sanctions list");
        }
        if (!customer.isActive()) {
            reasons.add("Customer account is inactive");
        }

        ScreeningOutcome outcome = reasons.isEmpty() ? ScreeningOutcome.COMPLIANT : ScreeningOutcome.HIGH_RISK;
        String summary = reasons.isEmpty() ? "Daily limit, monthly limit, sanctions and account checks passed."
                : String.join(". ", reasons) + ".";
        ComplianceReport report = reports.save(new ComplianceReport(payout, reviewer, outcome, summary,
                daily, monthly, dailyLimit, monthlyLimit, now));
        audit.save(new AuditEvent(payout, reviewer, "SCREENING", report.getReference() + " · " + summary));
        return report;
    }

    private BigDecimal completed(long customerId, LocalDate start, LocalDate end) {
        return payouts.sumCompleted(customerId, PayoutStatus.COMPLETED,
                start.atStartOfDay(Presentation.MALAYSIA).toInstant(),
                end.atStartOfDay(Presentation.MALAYSIA).toInstant()).orElse(BigDecimal.ZERO);
    }

    public List<PayoutRequest> awaitingScreening() {
        return payouts.findByStatusOrderByCreatedAtDescIdDesc(PayoutStatus.VERIFIED);
    }

    public List<ComplianceReport> history(ScreeningOutcome filter) {
        return reports.findAllByOrderByCreatedAtDesc().stream()
                .filter(report -> filter == null || report.getOutcome() == filter).toList();
    }

    public Optional<ComplianceReport> result(String payoutReference) {
        return reports.findByPayoutReference(payoutReference);
    }

    public PayoutRequest screeningDetails(String payoutReference) {
        return payouts.findByReference(payoutReference).orElseThrow(NotFoundException::new);
    }

    public BigDecimal dailyLimit() { return dailyLimit; }
    public BigDecimal monthlyLimit() { return monthlyLimit; }
}
