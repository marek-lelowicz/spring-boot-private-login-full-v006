
package com.example.privatelogin.service;


import com.example.privatelogin.audit.evners.AuditRevision;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.springframework.data.history.RevisionMetadata;
import org.springframework.stereotype.Service;



import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.util.StringUtils.hasText;

@RequiredArgsConstructor
@Service
public class RoleHistoryService {
    private final RoleRepository roleRepository;
    private final EntityManager em;

    public List<RoleRevisionDto> getRevisions(Long roleId, RoleHistoryFilter filter) {
        var revisions = roleRepository.findRevisions(roleId).getContent();
        AuditReader reader = AuditReaderFactory.get(em);

        List<RoleRevisionDto> mapped = revisions.stream().map(rev -> {


           /* RevisionMetadata<> meta = rev.getMetadata();
            String revTypeStr = null;
            if (meta instanceof RevisionMetadata erm) {
                var rt = erm.getRevisionType();        // enum
                revTypeStr = (rt != null) ? rt.name() : null;
            }
            var entity = rev.getEntity();*/

            RevisionMetadata<Long> meta = rev.getMetadata();
            RevisionType rt = RevisionType.fromRepresentation(meta.getRevisionType());
            String revTypeStr = (rt != null) ? rt.name() : null;

            Long revNo = rev.getMetadata().getRevisionNumber().orElse(null);
            Instant instant = rev.getMetadata().getRevisionInstant().orElse(null);
            AuditRevision ar = (revNo != null) ? reader.findRevision(AuditRevision.class, revNo) : null;
            Role entity = rev.getEntity();

            return RoleRevisionDto.builder()
                    .revisionNumber(revNo)
                    .revisionInstant(instant)
                    .username(ar != null ? ar.getUsername() : null)
                    .sessionId(ar != null ? ar.getSessionId() : null)
                    .ipAddress(ar != null ? ar.getIpAddress() : null)
                    .operationType(revTypeStr)
                    .revisionType(revTypeStr)
                    .name(entity != null ? entity.getName() : null)
                    .displayName(entity != null ? entity.getDisplayName() : null)
                    .active(entity != null && entity.isActive())
                    .build();
        }).collect(Collectors.toList());

        return applyFilter(mapped, filter);
    }

    public List<Long> getRevisionNumbers(Long roleId) {
        return roleRepository.findRevisions(roleId).getContent().stream()
                .map(r -> r.getMetadata().getRevisionNumber().orElse(null))
                .filter(Objects::nonNull)
                .sorted()
                .collect(Collectors.toList());
    }

    private List<RoleRevisionDto> applyFilter(List<RoleRevisionDto> list, RoleHistoryFilter f) {
        if (f == null) return list;
        return list.stream()
                .filter(d -> !hasText(f.username()) || (d.username() != null && d.username().toLowerCase().contains(f.username().toLowerCase())))
                .filter(d -> !hasText(f.operationType()) || (d.operationType() != null && d.operationType().equalsIgnoreCase(f.operationType())))
                .filter(d -> !hasText(f.ip()) || (d.ipAddress() != null && d.ipAddress().contains(f.ip())))
                .filter(d -> {
                    if (f.from() == null && f.to() == null) return true;
                    if (d.revisionInstant() == null) return false;
                    LocalDateTime ldt = LocalDateTime.ofInstant(d.revisionInstant(), ZoneId.systemDefault());
                    boolean ok = true;
                    if (f.from() != null) ok &= !ldt.isBefore(f.from());
                    if (f.to() != null) ok &= !ldt.isAfter(f.to());
                    return ok;
                })
                .sorted(Comparator.comparing(RoleRevisionDto::revisionNumber))
                .collect(Collectors.toList());
    }

    public record RoleHistoryFilter(String username, String operationType, String ip, LocalDateTime from, LocalDateTime to) {}

    @lombok.Builder
    public static class RoleRevisionDto {
        private Long revisionNumber;
        private Instant revisionInstant;
        private String username;
        private String sessionId;
        private String ipAddress;
        private String operationType;
        private String revisionType;
        private String name;
        private String displayName;
        private boolean active;

        public Long revisionNumber() { return revisionNumber; }
        public Instant revisionInstant() { return revisionInstant; }
        public String username() { return username; }
        public String sessionId() { return sessionId; }
        public String ipAddress() { return ipAddress; }
        public String operationType() { return operationType; }
        public String revisionType() { return revisionType; }
        public String name() { return name; }
        public String displayName() { return displayName; }
        public boolean active() { return active; }
    }
}
