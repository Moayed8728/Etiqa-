package com.etiqa.emoney.modules.payout.controller;

import com.etiqa.emoney.modules.payout.model.PayoutStatus;
import com.etiqa.emoney.modules.payout.service.PayoutService;
import com.etiqa.emoney.modules.wallet.service.WalletService;
import com.etiqa.emoney.security.AccountPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CustomerDashboardController {
    private final PayoutService payouts;
    private final WalletService wallets;

    public CustomerDashboardController(PayoutService payouts, WalletService wallets) {
        this.payouts = payouts;
        this.wallets = wallets;
    }

    @GetMapping("/dashboard")
    public String overview(@AuthenticationPrincipal AccountPrincipal account, Model model) {
        var history = payouts.customerHistory(account.id(), null, "");
        long completed = history.stream().filter(p -> p.getStatus() == PayoutStatus.COMPLETED).count();
        long inReview = history.stream().filter(p -> p.getStatus() == PayoutStatus.SUBMITTED
                || p.getStatus() == PayoutStatus.VERIFIED || p.getStatus() == PayoutStatus.APPROVED
                || p.getStatus() == PayoutStatus.PROCESSING).count();
        model.addAttribute("wallet", wallets.balance(account.id()).orElse(null));
        model.addAttribute("rows", history.stream().limit(5).toList());
        model.addAttribute("latestPayment", history.stream().filter(p -> p.getCompletedAt() != null)
                .max(java.util.Comparator.comparing(p -> p.getCompletedAt())).orElse(null));
        model.addAttribute("completed", completed);
        model.addAttribute("inReview", inReview);
        return "dashboard/customer";
    }
}
