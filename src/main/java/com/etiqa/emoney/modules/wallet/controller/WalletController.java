package com.etiqa.emoney.modules.wallet.controller;

import com.etiqa.emoney.modules.wallet.service.WalletService;
import com.etiqa.emoney.security.AccountPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/wallet")
public class WalletController {
    private final WalletService wallets;

    public WalletController(WalletService wallets) {
        this.wallets = wallets;
    }

    @GetMapping
    public String overview(@AuthenticationPrincipal AccountPrincipal account, Model model) {
        model.addAttribute("wallet", wallets.balance(account.id()).orElse(null));
        model.addAttribute("transactions", wallets.history(account.id()));
        return "wallet/index";
    }

    @GetMapping("/transactions/{reference}")
    public String transaction(@AuthenticationPrincipal AccountPrincipal account,
                              @PathVariable String reference, Model model) {
        model.addAttribute("transaction", wallets.transaction(reference, account.id()));
        return "wallet/transaction";
    }
}
