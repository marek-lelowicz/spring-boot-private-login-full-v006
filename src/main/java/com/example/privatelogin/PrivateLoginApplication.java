
package com.example.privatelogin;

import com.example.privatelogin.domain.RoleEntity;
import com.example.privatelogin.domain.UserEntity;
import com.example.privatelogin.repository.RoleRepository;
import com.example.privatelogin.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PrivateLoginApplication {
    public static void main(String[] args) {
        SpringApplication.run(PrivateLoginApplication.class, args);
    }

    @Bean
    CommandLineRunner seedUsers(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        return args -> {
            var roleUser = roles.findByName("ROLE_USER").orElseGet(() -> {
                var r = new RoleEntity();
                r.setName("ROLE_USER");
                return roles.save(r);
            });

            users.findByUsername("dev").orElseGet(() -> {
                var u = new UserEntity();
                u.setUsername("dev");
                u.setPassword(encoder.encode("123"));
                u.setRoles(Set.of(roleUser));
                return users.save(u);
            });
        };
    }
}
