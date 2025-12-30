
package com.example.privatelogin.config;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.util.matcher.IpAddressMatcher;

import java.util.List;
import java.util.function.Supplier;

public class CidrAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {
    private final List<String> cidrs;

    public CidrAuthorizationManager(List<String> cidrs) {
        this.cidrs = cidrs;
    }

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        if (cidrs == null || cidrs.isEmpty()) {
            return new AuthorizationDecision(false);
        }
        var request = context.getRequest();
        var clientIp = request.getRemoteAddr();
        boolean allowed = false;
        for (String cidr : cidrs) {
            if (cidr == null || cidr.isBlank()) continue;
            var matcher = new IpAddressMatcher(cidr.trim());
            if (matcher.matches(clientIp)) { allowed = true; break; }
        }
        return new AuthorizationDecision(allowed);
    }
}
