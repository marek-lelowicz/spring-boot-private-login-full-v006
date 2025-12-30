
package com.example.privatelogin.web.admin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/admin/roles")
public class RolesController {

   /* @GetMapping("/list")
    public String list(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("pageTitle", "Administracja / Role / Lista");
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        return "admin/roles/list";
    }*/

    @GetMapping("/audit")
    public String audit(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("pageTitle", "Administracja / Role / Audyt");
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        return "admin/roles/audit";
    }
}
