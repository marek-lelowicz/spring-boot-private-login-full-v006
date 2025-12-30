
package com.example.privatelogin.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        model.addAttribute("pageTitle", "Strona główna");
        return "index";
    }

    @GetMapping("/secure")
    public String secure(Model model, HttpServletRequest request, @AuthenticationPrincipal UserDetails principal) {
        model.addAttribute("clientIp", request.getRemoteAddr());
        model.addAttribute("principal", principal);
        model.addAttribute("pageTitle", "Strefa chroniona");
        return "secure";
    }
}
