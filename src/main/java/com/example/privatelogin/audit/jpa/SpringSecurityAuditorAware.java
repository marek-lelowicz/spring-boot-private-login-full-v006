
// src/main/java/com/example/config/SpringSecurityAuditorAware.java
package com.example.privatelogin.audit.jpa;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public class SpringSecurityAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            // Gdy brak użytkownika (np. zadania systemowe, importy) — ustaw „system”
            return Optional.of("system");
        }
        return Optional.ofNullable(auth.getName()); // username z principal
    }
}
