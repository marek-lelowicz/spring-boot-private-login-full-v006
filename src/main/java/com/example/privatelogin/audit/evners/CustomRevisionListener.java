
package com.example.privatelogin.audit.evners;


import com.example.privatelogin.audit.evners.util.IpHolder;
import com.example.privatelogin.audit.evners.util.SessionIdHolder;
import org.hibernate.envers.EntityTrackingRevisionListener;
import org.hibernate.envers.RevisionListener;
import org.hibernate.envers.RevisionType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.HashSet;
import java.util.Set;

public class CustomRevisionListener implements RevisionListener {

    private final Set<RevisionType> types = new HashSet<>();

    @Override
    public void newRevision(Object revisionEntity) {
        AuditRevision rev = (AuditRevision) revisionEntity;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = (auth != null && auth.isAuthenticated()) ? auth.getName() : "system";
        rev.setUsername(username);
        rev.setSessionId(SessionIdHolder.get());
        rev.setIpAddress(IpHolder.get());

    }
}
