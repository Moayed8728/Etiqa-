package com.etiqa.emoney.modules.payout.controller;

import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.payout.dto.PayoutForm;
import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.model.PayoutType;
import com.etiqa.emoney.modules.payout.service.PayoutService;
import com.etiqa.emoney.security.AccountPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/payouts")
public class PayoutController {
    private final PayoutService payouts;

    public PayoutController(PayoutService payouts) {
        this.payouts = payouts;
    }

    @GetMapping
    public String history(@AuthenticationPrincipal AccountPrincipal account,
                          @RequestParam(required = false) PayoutStatus status,
                          @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("rows", payouts.customerHistory(account.id(), status, q));
        model.addAttribute("statuses", PayoutStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("q", q);
        return "payout/history";
    }

    @GetMapping("/new")
    public String newRequest(@AuthenticationPrincipal AccountPrincipal account, Model model) {
        model.addAttribute("payoutForm", new PayoutForm(null, null, null, "", "", false, null));
        return formView(account, model);
    }

    @PostMapping
    public String submit(@AuthenticationPrincipal AccountPrincipal account,
                         @Valid @ModelAttribute PayoutForm payoutForm, BindingResult errors,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                String reference = payouts.submit(account.id(), payoutForm);
                redirect.addFlashAttribute("notice", "Request submitted. You can follow its progress here.");
                return "redirect:/payouts/" + reference;
            } catch (WorkflowException failure) {
                errors.reject("payout.invalid", failure.getMessage());
            }
        }
        return formView(account, model);
    }

    @GetMapping("/{reference}")
    public String detail(@AuthenticationPrincipal AccountPrincipal account,
                         @PathVariable String reference, Model model) {
        model.addAttribute("detail", payouts.customerDetail(reference, account.id()));
        model.addAttribute("evidencePath", "/payouts/" + reference + "/evidence");
        return "payout/detail";
    }

    @GetMapping("/{reference}/evidence")
    public ResponseEntity<byte[]> evidence(@AuthenticationPrincipal AccountPrincipal account,
                                           @PathVariable String reference) {
        return EvidenceDownload.attachment(payouts.customerEvidence(reference, account.id()));
    }

    private String formView(AccountPrincipal account, Model model) {
        model.addAttribute("policies", payouts.eligiblePolicies(account.id()));
        model.addAttribute("types", PayoutType.values());
        return "payout/form";
    }
}
