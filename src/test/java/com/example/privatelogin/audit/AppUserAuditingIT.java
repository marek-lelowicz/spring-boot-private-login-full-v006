
package com.example.privatelogin.audit;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.repository.AppUserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;

//@SpringBootTest
@Transactional
class AppUserAuditingIT {

    @Autowired
    AppUserRepository appUserRepository;

    @BeforeAll
    static void setTZ() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Warsaw"));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createdFieldsAreSetFromSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("marek", "pass")
        );



        AppUser u = AppUser.builder()
                .username("u1")
                .password("secret")
                .firstName("Marek")
                .lastName("Lelowicz")
                .email("u1@example.com")
                .enabled(true)
                .accountNonLocked(true)
                .build();
        u = appUserRepository.save(u);

        Assertions.assertNotNull(u.getCreatedDate());
        Assertions.assertEquals("marek", u.getCreatedBy());
        Assertions.assertEquals(ZoneId.of("Europe/Warsaw"), ZoneId.systemDefault());

        LocalDateTime now = LocalDateTime.now();
        Assertions.assertTrue(!u.getCreatedDate().isAfter(now.plusMinutes(2)) && !u.getCreatedDate().isBefore(now.minusMinutes(2)));
    }

    @Test
    void lastModifiedFieldsAreUpdatedOnChange() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("marek", "pass")
        );
        AppUser u = appUserRepository.save(AppUser.builder()
                .username("u2")
                .password("secret")
                .firstName("Anna")
                .lastName("Nowak")
                .email("u2@example.com")
                .enabled(true)
                .accountNonLocked(true)
                .build());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", "pass")
        );
        u.setLastName("Kowalska");
        u = appUserRepository.save(u);

        Assertions.assertNotNull(u.getLastModifiedDate());
        Assertions.assertEquals("admin", u.getLastModifiedBy());
        Assertions.assertTrue(u.getLastModifiedDate().isAfter(u.getCreatedDate()));
    }
}
