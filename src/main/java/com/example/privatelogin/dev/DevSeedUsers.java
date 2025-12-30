
package com.example.privatelogin.dev;

import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@RequiredArgsConstructor
public class DevSeedUsers {

    /**
     * Generowanie ról oraz użytkowników dla każdej roli.
     * Idempotentne – nie tworzy duplikatów, jeśli istnieją wpisy w bazie.
     */
    @Bean
    CommandLineRunner devSeed(AppUserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        return args -> {
            // --- 1) Definicje ról (name -> [displayName, description]) ---
            Map<String, String[]> roleData = new LinkedHashMap<>();
            roleData.put("ROLE_ADM", new String[]{"Administrator Techniczny",
                    "Dostęp do wszystkich funkcji administracyjnych, logów, parametrów, raportów, konfiguracji ról."});
            roleData.put("ROLE_HOST", new String[]{"Gospodarz Aplikacji",
                    "Dostęp do wszystkich funkcji merytorycznych, słowników i parametrów merytorycznych. Może podglądać uprawnienia."});
            roleData.put("ROLE_OPERATOR", new String[]{"Pracownik merytoryczny",
                    "Dostęp do funkcji merytorycznych bez możliwości edycji słowników, parametrów i zarządzania użytkownikami, kierowcami i pojazdami."});
            roleData.put("ROLE_OBSERVER", new String[]{"Obserwator",
                    "Tylko podgląd danych (bez edycji), brak dostępu do słowników."});
            roleData.put("ROLE_PRIVILEGE_ADMIN", new String[]{"Administrator Uprawnień",
                    "Może nadawać i odbierać role, ale nie może zmieniać własnych uprawnień ani nadawać roli Administratora Technicznego."});
            roleData.put("ROLE_VIP", new String[]{"VIP",
                    "Może wszystko a nawet wiecej"});

            // --- 2) Utworzenie ról (jeśli brak) ---
            for (var e : roleData.entrySet()) {
                String name = e.getKey();
                String display = e.getValue()[0];
                String desc = e.getValue()[1];
                roles.findByName(name).orElseGet(() -> roles.save(
                        Role.builder()
                                .name(name)
                                .displayName(display)
                                .description(desc)
                                .active(!name.equals("ROLE_VIP"))
                                .build()
                ));
            }

            // --- 3) Utworzenie użytkowników dla każdej roli ---
            // username -> [firstName, lastName, email, roleName]
            Map<String, String[]> userData = new LinkedHashMap<>();
            userData.put("adm", new String[]{"Adam", "Admin", "adm@example.com", "ROLE_ADM"});
            userData.put("host", new String[]{"Halina", "Host", "host@example.com", "ROLE_HOST"});
            userData.put("operator", new String[]{"Oskar", "Operator", "operator@example.com", "ROLE_OPERATOR"});
            userData.put("observer", new String[]{"Ola", "Observer", "observer@example.com", "ROLE_OBSERVER"});
            userData.put("privadmin", new String[]{"Paweł", "PrivAdmin", "privadmin@example.com", "ROLE_PRIVILEGE_ADMIN"});
            userData.put("dev", new String[]{"Marek", "Developer", "dev@example.com", "ROLE_PRIVILEGE_ADMIN"});


            for (var e : userData.entrySet()) {
                final String username = e.getKey();
                final String first = e.getValue()[0];
                final String last = e.getValue()[1];
                final String email = e.getValue()[2];
                final String roleName = e.getValue()[3];

                var role = roles.findByName(roleName).orElseThrow();

                users.findByUsername(username).orElseGet(() -> {
                    AppUser u = new AppUser();
                    u.setUsername(username);
                    u.setPassword(encoder.encode("123"));
                    u.setFirstName(first);
                    u.setLastName(last);
                    u.setEmail(email);
                    if (username.equals("dev")) {
                        u.setRoles(new HashSet<>(roles.findAll()));
                    } else {
                        u.setRoles(Set.of(role));
                    }
                    return users.save(u);
                });
            }
        };
    }
}
