package com.etiqa.emoney.modules.authentication.controller;

import com.etiqa.emoney.exception.WorkflowException;
import com.etiqa.emoney.modules.authentication.dto.LoginForm;
import com.etiqa.emoney.modules.authentication.model.Role;
import com.etiqa.emoney.modules.authentication.service.DemoCodeDelivery;
import com.etiqa.emoney.modules.authentication.service.SignInService;
import com.etiqa.emoney.security.AccountPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SignInController {
    private final SignInService signIn;
    private final DemoCodeDelivery delivery;

    public SignInController(SignInService signIn, DemoCodeDelivery delivery) {
        this.signIn = signIn;
        this.delivery = delivery;
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal AccountPrincipal account) {
        return account.role() == Role.CUSTOMER ? "redirect:/dashboard" : "redirect:/processing";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AccountPrincipal account, Model model) {
        if (account != null) {
            return "redirect:/";
        }
        model.addAttribute("loginForm", new LoginForm("", ""));
        model.addAttribute("demo", delivery.isEnabled());
        return "auth/login";
    }

    @PostMapping("/login")
    public String credentials(@AuthenticationPrincipal AccountPrincipal account,
                              @Valid @ModelAttribute LoginForm loginForm, BindingResult errors,
                              HttpServletRequest request, RedirectAttributes flash, Model model) {
        if (account != null) {
            return "redirect:/";
        }
        if (!errors.hasErrors()) {
            try {
                signIn.start(loginForm, request);
                return "redirect:/verify";
            } catch (WorkflowException failure) {
                flash.addFlashAttribute("error", failure.getMessage());
                return "redirect:/login";
            }
        }
        model.addAttribute("demo", delivery.isEnabled());
        return "auth/login";
    }

    @GetMapping("/verify")
    public String challenge(@AuthenticationPrincipal AccountPrincipal account, HttpServletRequest request, Model model) {
        if (account != null) {
            return "redirect:/";
        }
        if (!signIn.hasChallenge(request.getSession(false))) {
            return "redirect:/login";
        }
        model.addAttribute("demo", delivery.isEnabled());
        return "auth/verify";
    }

    @PostMapping("/verify")
    public String verify(@AuthenticationPrincipal AccountPrincipal account,
                         @RequestParam(defaultValue = "") String code, HttpServletRequest request,
                         HttpServletResponse response, RedirectAttributes flash) {
        if (account != null) {
            return "redirect:/";
        }
        try {
            signIn.verify(code, request, response);
            return "redirect:/";
        } catch (WorkflowException failure) {
            flash.addFlashAttribute("error", failure.getMessage());
            return "redirect:/login";
        }
    }

    @GetMapping("/denied")
    public String denied(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/403";
    }
}
