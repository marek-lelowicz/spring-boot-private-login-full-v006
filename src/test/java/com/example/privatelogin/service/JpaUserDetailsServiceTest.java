
package com.example.privatelogin.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JpaUserDetailsServiceTest {

    @Autowired
    JpaUserDetailsService service;

    @Test
    void loadsSeededUser() {
        UserDetails ud = service.loadUserByUsername("dev");
        assertNotNull(ud);
        assertEquals("dev", ud.getUsername());
        assertTrue(ud.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
    }
}
