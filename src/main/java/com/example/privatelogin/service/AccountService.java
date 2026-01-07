
package com.example.privatelogin.service;

import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AccountService {
    private static final Logger log = LogManager.getLogger("com.example.privatelogin.security");
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public void changePassword(String username, String currentPassword, String newPassword) {
        AppUser user = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("Użytkownik nie istnieje"));
        if (!encoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Nieprawidłowe obecne hasło");
        }


        user.setPassword(encoder.encode(newPassword));
        user.setPasswordChangedAt(LocalDate.now());
        users.save(user);
        log.info("PASSWORD_CHANGE");
    }
}
