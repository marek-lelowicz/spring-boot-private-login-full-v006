package com.example.privatelogin;

import com.example.privatelogin.audit.evners.AuditRevision;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import static org.hibernate.validator.internal.util.Contracts.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class EnversRevisionTableIT {

    @Autowired
    RoleRepository roleRepository;
    @PersistenceContext
    EntityManager em;

    @Test
    void customRevisionTableStoresUsername() {
        // załóżmy, że SecurityContext jest ustawiony na „marek”
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("marek", "pass")
        );

        Role r = roleRepository.save(Role.builder().name("ADMIN").active(true).build());
        r.setDescription("changed");
        roleRepository.save(r);

        // pobierz ostatnią rewizję:
        var last = roleRepository.findLastChangeRevision(r.getId()).orElseThrow();
        Long revNo = last.getRevisionNumber().orElseThrow();

        AuditReader reader = AuditReaderFactory.get(em);
        AuditRevision rev = reader.findRevision(AuditRevision.class, revNo);

        assertEquals("marek", rev.getUsername());
        assertNotNull(rev.getTimestamp());
    }


    @Test
    @Transactional
    void deletingRoleMustProduceDELInAudit() {
        Role r = roleRepository.save(Role.builder().name("TEMP").active(true).build());
        em.flush();

        roleRepository.delete(r);
        em.flush();

        // Wyciągamy ostatnią rewizję tej roli
        var last = roleRepository.findLastChangeRevision(r.getId()).orElseThrow();
        Long lastRev = last.getRevisionNumber().orElseThrow();

        // 1) Sprawdź REVTYPE w roles_AUD (powinien być DEL)
        AuditReader reader = AuditReaderFactory.get(em);
        Object[] row = (Object[]) em.createNativeQuery(
                        "select REVTYPE from roles_AUD where id = :id and REV = :rev")
                .setParameter("id", r.getId())
                .setParameter("rev", lastRev)
                .getSingleResult();
        Integer revtype = (Integer) row[0];
        assertEquals(2, revtype); // 0=ADD, 1=MOD, 2=DEL

        // 2) Sprawdź Twoją tabelę audit_rev (operation_type / revision_type)
        AuditRevision ar = reader.findRevision(AuditRevision.class, lastRev);
        assertEquals("DELETE", ar.getOperationType());
        assertEquals("DEL", ar.getRevisionType());
    }

}

