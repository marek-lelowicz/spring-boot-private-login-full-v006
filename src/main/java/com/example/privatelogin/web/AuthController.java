
package com.example.privatelogin.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {
    @GetMapping("/login")
    public String login(@RequestParam(value = "error", required = false) String error,
                        @RequestParam(value = "logout", required = false) String logout,
                        Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Nieudane logowanie. Sprawdź dane i spróbuj ponownie.");
        }
        if (logout != null) {
            model.addAttribute("logoutMessage", "Zostałeś pomyślnie wylogowany.");
        }
        model.addAttribute("pageTitle", "Logowanie");
        return "login";
    }
}
