
package com.example.privatelogin.web.admin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/admin/audit")
public class AdminAuditController {

    @GetMapping("/login")
    public String login(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("pageTitle", "Administracja / Audyt / Logowanie");
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        return "admin/audit/login";
    }

    @GetMapping("/logout")
    public String logout(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("pageTitle", "Administracja / Audyt / Wylogowanie");
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        return "admin/audit/logout";
    }

    @GetMapping("/sessions")
    public String sessions(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("pageTitle", "Administracja / Audyt / Sesje");
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        return "admin/audit/sessions";
    }
}
