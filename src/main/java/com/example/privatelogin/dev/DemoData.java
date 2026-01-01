package com.example.privatelogin.dev;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.service.AppUserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

//@Configuration
public class DemoData {
    @Bean
    CommandLineRunner init(AppUserService service){
        return args -> {
            for (int i=1;i<=55;i++){
                AppUser u = AppUser.builder()
                        .username("user"+i)
                        .password("{noop}pass")
                        .firstName("Imie"+i)
                        .lastName("Nazwisko"+i)
                        .email("user"+i+"@example.com")
                        .enabled(i%3!=0)
                        .build();
                service.save(u);
            }
        };
    }
}
