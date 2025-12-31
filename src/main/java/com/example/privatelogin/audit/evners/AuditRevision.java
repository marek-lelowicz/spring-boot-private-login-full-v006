package com.example.privatelogin.audit.evners;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionListener;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

@Entity
@Table(name = "audit_rev") // ← Twoja niestandardowa tabela rewizji
@Getter @Setter
@RevisionEntity(CustomRevisionListener.class) // ← listener do wypełniania pól niestandardowych
public class AuditRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    @Column(name = "revision_id") // ← niestandardowa nazwa kolumny z numerem rewizji
    private Long id;

    @RevisionTimestamp
    @Column(name = "rev_timestamp") // ← niestandardowa nazwa kolumny ze znacznikiem czasu
    private Long timestamp;

    // ---- Dodatkowe pola, które chcesz przechowywać w tabeli rewizji:
    @Column(name = "username", length = 256)
    private String username;

    @Column(name = "session_id", length = 128)
    private String sessionId;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "operation_type", length = 32)
    private String operationType; // INSERT/UPDATE/DELETE/MIXED

    @Column(name = "revision_type", length = 16)
    private String revisionType; // ADD/MOD/DEL or null for MIXED
}
