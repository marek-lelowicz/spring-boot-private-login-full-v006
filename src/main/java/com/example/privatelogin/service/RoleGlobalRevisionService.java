
package com.example.privatelogin.service;


import com.example.privatelogin.domain.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.hibernate.envers.query.AuditQuery;
import org.springframework.data.history.RevisionMetadata;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


@Service
public class RoleGlobalRevisionService {

    @PersistenceContext
    private EntityManager em;

    private static final String EOL = System.lineSeparator();
    private  Map<String, String> m = Map.of("ADD","INSERT","MOD","UPDATE","DEL","DELETE");

    public PageResult findAllRevisions(GlobalFilters f, int page, int size, String sort, String dir) {
        AuditReader reader = AuditReaderFactory.get(em);

        // Domyślny zakres: ostatnie 90 dni (jeśli brak wszystkich filtrów czasowych)
        if (f != null && f.from == null && f.to == null) {
            f.from = LocalDateTime.now().minus(90, ChronoUnit.DAYS);
        }

        AuditQuery q = reader.createQuery()
                // forRevisionsOfEntity(Class entityClass, boolean selectEntitiesOnly, boolean selectDeletedEntities)
                // selectEntitiesOnly=false => zwróci (entity, revisionEntity, revisionType) jeśli nie użyjesz projekcji
                // ale ty używasz projekcji, więc zwróci "płaskie" Object[]
                .forRevisionsOfEntity(Role.class, false, true)
                // metadane Envers:
                .addProjection(AuditEntity.revisionNumber())
                .addProjection(AuditEntity.revisionType()) // ← TU bierzesz ADD/MOD/DEL z metadanych
                // właściwości Twojej encji rewizji (jeśli chcesz nadal je mieć):
                .addProjection(AuditEntity.revisionProperty("timestamp"))
                .addProjection(AuditEntity.revisionProperty("username"))
                .addProjection(AuditEntity.revisionProperty("sessionId"))
                .addProjection(AuditEntity.revisionProperty("ipAddress"))
                .addProjection(AuditEntity.revisionProperty("operationType"))
                // snapshot pól encji Role w danej rewizji:
                .addProjection(AuditEntity.property("id"))
                .addProjection(AuditEntity.property("name"))
                .addProjection(AuditEntity.property("displayName"))
                .addProjection(AuditEntity.property("description"))
                .addProjection(AuditEntity.property("active"));

        applyFilters(q, f);
        applySort(q, sort, dir);

        long total = countTotal(reader, f);

        int firstResult = Math.max(page, 0) * Math.max(size, 1);
        q.setFirstResult(firstResult);
        q.setMaxResults(size);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();
        List<Row> content = new ArrayList<>();
        for (Object[] r : rows) {
            Long revNumber = asLong(r[0]);
            RevisionType rt = (RevisionType) r[1]; // ✅ enum ADD/MOD/DEL
            String _rtype = (rt != null) ? rt.name() : null; // ✅ "ADD"/"MOD"/"DEL"
            Long ts = asLong(r[2]);
            String _username = (String) r[3];
            String _sess = (String) r[4];
            String _ip = (String) r[5];
            String _op = m.get((rt != null) ? rt.name() : "UNKNOWN");
            Long roleId = asLong(r[7]);
            String roleName = (String) r[8];
            String roleDisplayName = (String) r[9];
            String roleDesc = (String) r[10];
            Boolean roleActive = (Boolean) r[11];

            content.add(new Row(
                    revNumber,
                    ts != null ? Instant.ofEpochMilli(ts) : null,
                    _username, _sess, _ip, _op, _rtype,
                    roleId, roleName, roleDisplayName, roleDesc, roleActive
            ));
        }

        return new PageResult(content, total, page, size);
    }

    public String toCsv(PageResult page, GlobalFilters f) {
        StringBuilder sb = new StringBuilder();
        // Header
        sb.append("revisionNumber;revisionInstant;username;sessionId;ipAddress;operationType;revisionType;roleId;name;displayName;description;active");
        // Rows
        for (Row r : page.content()) {
            sb.append(nullSafe(r.revisionNumber())).append(';')
              .append(nullSafe(r.revisionInstant())).append(';')
              .append(nullSafe(r.username())).append(';')
              .append(nullSafe(r.sessionId())).append(';')
              .append(nullSafe(r.ipAddress())).append(';')
              .append(nullSafe(r.operationType())).append(';')
              .append(nullSafe(r.revisionType())).append(';')
              .append(nullSafe(r.roleId())).append(';')
              .append(escapeCsv(r.name())).append(';')
              .append(escapeCsv(r.displayName())).append(';')
              .append(escapeCsv(r.description())).append(';')
              .append(nullSafe(r.active()))
              .append(EOL);
        }
        return sb.toString();
    }

    private void applyFilters(AuditQuery q, GlobalFilters f) {
        if (f == null) return;
        if (f.username != null && !f.username.isBlank()) {
            q.add(AuditEntity.revisionProperty("username").ilike("%" + f.username + "%"));
        }
        if (f.sessionId != null && !f.sessionId.isBlank()) {
            q.add(AuditEntity.revisionProperty("sessionId").ilike("%" + f.sessionId + "%"));
        }
        if (f.ipAddress != null && !f.ipAddress.isBlank()) {
            q.add(AuditEntity.revisionProperty("ipAddress").ilike("%" + f.ipAddress + "%"));
        }
        if (f.operationType != null && !f.operationType.isBlank()) {
            q.add(AuditEntity.revisionProperty("operationType").eq(f.operationType));
        }
        if (f.revisionType != null && !f.revisionType.isBlank()) {
            q.add(AuditEntity.revisionProperty("revisionType").eq(f.revisionType));
        }
        if (f.from != null) {
            q.add(AuditEntity.revisionProperty("timestamp").ge(toInstantMillis(f.from)));
        }
        if (f.to != null) {
            q.add(AuditEntity.revisionProperty("timestamp").le(toInstantMillis(f.to)));
        }
        if (f.name != null && !f.name.isBlank()) {
            q.add(AuditEntity.property("name").ilike("%" + f.name + "%"));
        }
        if (f.displayName != null && !f.displayName.isBlank()) {
            q.add(AuditEntity.property("displayName").ilike("%" + f.displayName + "%"));
        }
        if (f.description != null && !f.description.isBlank()) {
            q.add(AuditEntity.property("description").ilike("%" + f.description + "%"));
        }
        if (f.active != null) {
            q.add(AuditEntity.property("active").eq(f.active));
        }
    }

    private void applySort(AuditQuery q, String sort, String dir) {
        boolean asc = !"desc".equalsIgnoreCase(dir);
        String s = sort != null ? sort : "timestamp";
        switch (s) {
            case "revisionNumber" -> q.addOrder(asc ? AuditEntity.revisionNumber().asc() : AuditEntity.revisionNumber().desc());
            case "username" -> q.addOrder(asc ? AuditEntity.revisionProperty("username").asc() : AuditEntity.revisionProperty("username").desc());
            case "operationType" -> q.addOrder(asc ? AuditEntity.revisionProperty("operationType").asc() : AuditEntity.revisionProperty("operationType").desc());
            case "revisionType" -> q.addOrder(asc ? AuditEntity.revisionProperty("revisionType").asc() : AuditEntity.revisionProperty("revisionType").desc());
            case "id" -> q.addOrder(asc ? AuditEntity.property("id").asc() : AuditEntity.property("id").desc());
            case "name" -> q.addOrder(asc ? AuditEntity.property("name").asc() : AuditEntity.property("name").desc());
            case "displayName" -> q.addOrder(asc ? AuditEntity.property("displayName").asc() : AuditEntity.property("displayName").desc());
            case "active" -> q.addOrder(asc ? AuditEntity.property("active").asc() : AuditEntity.property("active").desc());
            default -> q.addOrder(asc ? AuditEntity.revisionProperty("timestamp").asc() : AuditEntity.revisionProperty("timestamp").desc());
        }
    }

    private long countTotal(AuditReader reader, GlobalFilters f) {
        AuditQuery cq = reader.createQuery()
                .forRevisionsOfEntity(Role.class, false, true)
                .addProjection(AuditEntity.revisionNumber());
        applyFilters(cq, f);
        @SuppressWarnings("unchecked")
        List<Object> revs = cq.getResultList();
        return revs.size();
    }

    private static long toInstantMillis(LocalDateTime ldt) {
        return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static Long asLong(Object x) {
        if (x == null) return null;
        if (x instanceof Long l) return l;
        if (x instanceof Number n) return n.longValue();
        return Long.parseLong(x.toString());
    }

    private static String nullSafe(Object o) {
        if (o == null) return "";
        if (o instanceof Instant i) return i.toString();
        return String.valueOf(o);
    }


    private static String escapeCsv(String s) {
        if (s == null) return "";
        // Jeśli używasz średnika jako separatora, traktujemy go jak znak wymagający cytowania.
        final String needsQuoteChars = ";\n\r\""; // ; separator, \n \r nowe linie, " cudzysłów

        boolean quote = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (needsQuoteChars.indexOf(c) >= 0) {
                quote = true;
                break;
            }
        }

        // Podwajanie cudzysłowów wewnątrz pola CSV (RFC 4180: "" reprezentuje ")
        String t = s.replace("\"", "\"\"");

        // Jeśli trzeba, owiń w cudzysłowy
        return quote ? "\"" + t + "\"" : t;
    }


    // ===== DTOs =====
    public static class GlobalFilters {
        public String username;
        public String sessionId;
        public String ipAddress;
        public String operationType; // INSERT/UPDATE/DELETE/MIXED
        public String revisionType;  // ADD/MOD/DEL
        public LocalDateTime from;
        public LocalDateTime to;
        public String name;
        public String displayName;
        public String description;
        public Boolean active;
    }

    public record Row(
            Long revisionNumber,
            Instant revisionInstant,
            String username,
            String sessionId,
            String ipAddress,
            String operationType,
            String revisionType,
            Long roleId,
            String name,
            String displayName,
            String description,
            Boolean active
    ) {}

    public record PageResult(List<Row> content, long total, int page, int size) {}
}
