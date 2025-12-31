package com.example.privatelogin.audit;

import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class UsernameRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        AuditRevision rev = (AuditRevision) revisionEntity;

        // Użytkownik z kontekstu Spring Security:
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = (auth != null && auth.isAuthenticated()) ? auth.getName() : "system";
        rev.setUsername(username);

        /*// Przykładowo: IP z jakiegoś ThreadLocal / RequestContext (jeśli masz):
        String ip = RequestIpHolder.getCurrentIp(); // Twój mechanizm – przykładowy
        rev.setIpAddress(ip);

        // Identyfikator tenant'a (multi-tenant scenario), jeśli używasz:
        rev.setTenantId(TenantContextHolder.getCurrentTenant()); // Twój mechanizm – przykładowy*/
    }
}
