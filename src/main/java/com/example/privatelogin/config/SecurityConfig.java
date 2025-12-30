
package com.example.privatelogin.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.ForwardedHeaderFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final LoggingMdcFilter loggingMdcFilter;
    private final com.example.privatelogin.config.handlers.CustomAuthenticationSuccessHandler successHandler;
    private final com.example.privatelogin.config.handlers.CustomLogoutSuccessHandler logoutSuccessHandler;
    private final AllowedIpProperties allowedIpProperties;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        var loginIpAuthorizationManager = new CidrAuthorizationManager(allowedIpProperties.getAllowedCidrs());

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()
                .requestMatchers("/login", "/login/**").access(loginIpAuthorizationManager)
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/secure/**", "/admin/**", "/account/**").authenticated()
                .anyRequest().permitAll()
            )
            .formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(successHandler)
                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler(logoutSuccessHandler)
                .permitAll()
            )
            .headers(headers -> headers.frameOptions(Customizer.withDefaults()).disable())
            .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"));

        http.addFilterBefore(loggingMdcFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
