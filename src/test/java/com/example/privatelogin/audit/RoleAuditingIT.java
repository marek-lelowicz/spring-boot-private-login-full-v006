
package com.example.privatelogin.audit;


import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.RoleRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;

@SpringBootTest
@Transactional
class RoleAuditingIT {

    @Autowired
    RoleRepository roleRepository;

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

        Role r = Role.builder().name("ADMIN").active(true).build();
        r = roleRepository.save(r);

        Assertions.assertNotNull(r.getCreatedDate(), "createdDate should be set");
        Assertions.assertNotNull(r.getCreatedBy(), "createdBy should be set");
        Assertions.assertEquals("marek", r.getCreatedBy());

        // Verify system time zone
        Assertions.assertEquals(ZoneId.of("Europe/Warsaw"), ZoneId.systemDefault());

        // createdDate ~ now (tolerance 2 minutes)
        LocalDateTime now = LocalDateTime.now();
        Assertions.assertTrue(!r.getCreatedDate().isAfter(now.plusMinutes(2)) && !r.getCreatedDate().isBefore(now.minusMinutes(2)));
    }

   // @Test
    void lastModifiedFieldsAreUpdatedOnChange() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("marek", "pass")
        );

        Role r = roleRepository.save(Role.builder().name("USER").active(true).build());

        // update as anna
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anna", "pass")
        );
        r.setDescription("updated");
        r = roleRepository.save(r);

        Assertions.assertNotNull(r.getLastModifiedDate());
        Assertions.assertEquals("anna", r.getLastModifiedBy());
        Assertions.assertTrue(r.getLastModifiedDate().isAfter(r.getCreatedDate()));
    }
}
