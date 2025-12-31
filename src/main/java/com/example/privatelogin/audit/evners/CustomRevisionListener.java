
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

       /* if (types.isEmpty()) {
            rev.setOperationType(null);
            rev.setRevisionType(null);
        } else if (types.size() == 1) {
            RevisionType t = types.iterator().next();
            rev.setRevisionType(mapRevisionType(t));
            rev.setOperationType(mapOperationType(t));
        } else {
            rev.setRevisionType(null);
            rev.setOperationType("MIXED");
        }
        types.clear();
    }*/

    /*private String mapRevisionType(RevisionType t) {
        return switch (t) {
            case ADD -> "ADD";
            case MOD -> "MOD";
            case DEL -> "DEL";
        };
    }

    private String mapOperationType(RevisionType t) {
        return switch (t) {
            case ADD -> "INSERT";
            case MOD -> "UPDATE";
            case DEL -> "DELETE";
        };
    }*/

    /*@Override
    public void entityChanged(Class aClass, String s, Object o, RevisionType revisionType, Object o1) {
        types.add(revisionType);
    }*/
    }
}
