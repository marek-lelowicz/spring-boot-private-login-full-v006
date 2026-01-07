
package com.example.privatelogin.web.account;

import com.example.privatelogin.service.AccountService;
import com.example.privatelogin.web.shared.BreadcrumbsBuilder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/account/password")
@RequiredArgsConstructor
public class AccountPasswordController {

    private final AccountService accountService;

    @GetMapping
    public String form(Model model) {
        model.addAttribute("pageTitle", "Zmiana hasła");
        model.addAttribute("passwordChangeRequest", new PasswordChangeRequest());
        model.addAttribute("breadcrumbs", BreadcrumbsBuilder.accountPassword());
        return "admin/account/password-change";
    }

    @PostMapping
    public String change(@AuthenticationPrincipal UserDetails principal,
                         @Valid PasswordChangeRequest req,
                         Model model) {
        accountService.changePassword(principal.getUsername(), req.getCurrentPassword(), req.getNewPassword());
        model.addAttribute("successMessage", "Hasło zostało zaktualizowane.");
        model.addAttribute("breadcrumbs", BreadcrumbsBuilder.accountPassword());
        return "admin/account/password-change";
    }
}
