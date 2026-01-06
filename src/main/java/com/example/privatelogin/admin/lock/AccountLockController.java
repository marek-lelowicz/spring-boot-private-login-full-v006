package com.example.privatelogin.admin.lock;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Prosty panel administracyjny do ręcznego uruchomienia blokowania kont.
 */
@Controller
@RequestMapping("/admin/account-lock")
@RequiredArgsConstructor
public class AccountLockController {

    private final AccountLockService accountLockService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PRIVILAGE_ADMIN')")
    public String view(Model model) {
        model.addAttribute("inactiveDays", accountLockService.getInactiveDays());
        return "admin/account-lock";
    }

    @PostMapping("/run")
    @PreAuthorize("hasAnyRole('ADMIN','PRIVILAGE_ADMIN')")
    public String run(RedirectAttributes ra) {
        int locked = accountLockService.lockInactiveUsers();
        ra.addFlashAttribute("message", "Zablokowano " + locked + " kont.");
        return "redirect:/admin/account-lock";
    }
}
