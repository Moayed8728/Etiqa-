package com.etiqa.emoney.modules.processing.controller;

import com.etiqa.emoney.common.AuditRepository;
import com.etiqa.emoney.exception.SettlementException;
import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.service.ComplianceService;
import com.etiqa.emoney.modules.payout.controller.EvidenceDownload;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.service.PayoutService;
import com.etiqa.emoney.modules.processing.repository.ApprovalRepository;
import com.etiqa.emoney.modules.processing.service.ApprovalService;
import com.etiqa.emoney.security.AccountPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.TransactionException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/processing")
public class ProcessingController {
    private static final Logger LOG = LoggerFactory.getLogger(ProcessingController.class);
    private final ApprovalService workflow;
    private final PayoutService payouts;
    private final ApprovalRepository approvals;
    private final ComplianceService compliance;
    private final AuditRepository audit;

    public ProcessingController(ApprovalService workflow, PayoutService payouts, ApprovalRepository approvals,
                                ComplianceService compliance, AuditRepository audit) {
        this.workflow = workflow;
        this.payouts = payouts;
        this.approvals = approvals;
        this.compliance = compliance;
        this.audit = audit;
    }

    @GetMapping
    public String queue(@RequestParam(defaultValue = "pending") String view,
                        @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("rows", payouts.staffQueue(view, q));
        model.addAttribute("pending", payouts.countByStatus(PayoutStatus.SUBMITTED, PayoutStatus.VERIFIED));
        model.addAttribute("completed", payouts.countByStatus(PayoutStatus.COMPLETED));
        model.addAttribute("closed", payouts.countByStatus(PayoutStatus.REJECTED, PayoutStatus.HIGH_RISK));
        model.addAttribute("view", view);
        model.addAttribute("q", q);
        return "processing/index";
    }

    @GetMapping("/{reference}")
    public String detail(@PathVariable String reference, Model model) {
        var detail = payouts.staffDetail(reference);
        model.addAttribute("detail", detail);
        model.addAttribute("evidencePath", "/processing/" + reference + "/evidence");
        model.addAttribute("report", compliance.result(reference).orElse(null));
        model.addAttribute("approval", approvals.findByPayoutId(detail.payout().getId()).orElse(null));
        model.addAttribute("audit", audit.findByPayoutIdOrderByIdDesc(detail.payout().getId()));
        return "processing/detail";
    }

    @GetMapping("/{reference}/evidence")
    public ResponseEntity<byte[]> evidence(@PathVariable String reference) {
        return EvidenceDownload.attachment(payouts.staffEvidence(reference));
    }

    @PostMapping("/{reference}/verify")
    public String verify(@PathVariable String reference, @RequestParam(defaultValue = "false") boolean reviewed,
                         @AuthenticationPrincipal AccountPrincipal reviewer, RedirectAttributes redirect) {
        try {
            workflow.verify(reference, reviewer.id(), reviewed);
            redirect.addFlashAttribute("notice", "Eligibility verified. The request is ready for approval and screening.");
        } catch (WorkflowException failure) {
            redirect.addFlashAttribute("error", failure.getMessage());
        }
        return back(reference);
    }

    @PostMapping("/{reference}/reject")
    public String reject(@PathVariable String reference, @RequestParam(defaultValue = "") String reason,
                         @AuthenticationPrincipal AccountPrincipal reviewer, RedirectAttributes redirect) {
        try {
            workflow.reject(reference, reviewer.id(), reason);
            redirect.addFlashAttribute("notice", "Request rejected. The reason is visible to the customer.");
        } catch (WorkflowException failure) {
            redirect.addFlashAttribute("error", failure.getMessage());
        }
        return back(reference);
    }

    @PostMapping("/{reference}/approve")
    public String approve(@PathVariable String reference, @AuthenticationPrincipal AccountPrincipal reviewer,
                          RedirectAttributes redirect) {
        try {
            ScreeningOutcome outcome = workflow.approve(reference, reviewer.id());
            if (outcome == ScreeningOutcome.HIGH_RISK) {
                redirect.addFlashAttribute("error", "Screening flagged this request. Open the compliance report for details.");
            } else {
                redirect.addFlashAttribute("notice", "Screening passed. The simulated payment completed and the wallet was credited.");
            }
        } catch (WorkflowException failure) {
            redirect.addFlashAttribute("error", failure.getMessage());
        } catch (SettlementException | DataAccessException | TransactionException failure) {
            LOG.error("Approval and wallet settlement failed for {}", reference, failure);
            try {
                workflow.recordSettlementFailure(reference, reviewer.id());
            } catch (DataAccessException | TransactionException auditFailure) {
                LOG.error("Could not persist the finance failure alert for {}", reference, auditFailure);
            }
            redirect.addFlashAttribute("error", "The approval could not be confirmed. Refresh the request and check its audit log.");
        }
        return back(reference);
    }

    private String back(String reference) {
        return "redirect:/processing/" + reference;
    }
}
