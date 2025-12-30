
package com.example.privatelogin.config.handlers;

import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.repository.AppUserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;

@Log4j2
@Component
@RequiredArgsConstructor
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final AppUserRepository users;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        String username = authentication.getName();
        users.findByUsername(username).ifPresent(u -> {
            u.setLastLoginAt(LocalDate.now());
            u.setFailedLoginAttempts(0);
            users.save(u);
        });
        log.info("LOGIN_SUCCESS");
        response.sendRedirect(request.getContextPath() + "/secure");
    }
}
