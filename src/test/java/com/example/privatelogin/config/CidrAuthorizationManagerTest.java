
package com.example.privatelogin.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;

public class CidrAuthorizationManagerTest {

    @Test
    void allowsPrivateIp() {
        var mgr = new CidrAuthorizationManager(java.util.List.of("192.168.0.0/16", "10.0.0.0/8"));
        var req = new MockHttpServletRequest();
        req.setRemoteAddr("192.168.50.10");
        var ctx = new RequestAuthorizationContext(req);
        var decision = mgr.check(() -> null, ctx);
        assertTrue(decision.isGranted());
    }

    @Test
    void deniesPublicIp() {
        var mgr = new CidrAuthorizationManager(java.util.List.of("192.168.0.0/16"));
        var req = new MockHttpServletRequest();
        req.setRemoteAddr("8.8.8.8");
        var ctx = new RequestAuthorizationContext(req);
        var decision = mgr.check(() -> null, ctx);
        assertFalse(decision.isGranted());
    }
}
