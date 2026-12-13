package com.etiqa.emoney.modules.compliance.controller;

import com.etiqa.emoney.modules.compliance.model.ScreeningOutcome;
import com.etiqa.emoney.modules.compliance.service.ComplianceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/compliance")
public class ComplianceController {
    private final ComplianceService compliance;

    public ComplianceController(ComplianceService compliance) {
        this.compliance = compliance;
    }

    @GetMapping
    public String overview(@RequestParam(required = false) ScreeningOutcome outcome, Model model) {
        model.addAttribute("queue", compliance.awaitingScreening());
        model.addAttribute("reports", compliance.history(outcome));
        model.addAttribute("outcomes", ScreeningOutcome.values());
        model.addAttribute("filter", outcome);
        model.addAttribute("dailyLimit", compliance.dailyLimit());
        model.addAttribute("monthlyLimit", compliance.monthlyLimit());
        return "compliance/index";
    }

    @GetMapping("/{reference}")
    public String detail(@PathVariable String reference, Model model) {
        model.addAttribute("payout", compliance.screeningDetails(reference));
        model.addAttribute("report", compliance.result(reference).orElse(null));
        return "compliance/detail";
    }
}
