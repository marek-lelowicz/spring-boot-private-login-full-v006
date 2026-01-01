package com.example.privatelogin.service;

import com.example.privatelogin.audit.evners.AuditRevision;

import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.dto.AppUserFilter;
import com.example.privatelogin.repository.AppUserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class AuditService {
    private final EntityManager em;
    private final AppUserRepository appUserRepository;

    public static record UserRevisionEntry(Long userId, String username, String firstName, String lastName, String email,
                                          Boolean enabled, Long revisionId, Long revTimestamp,
                                          String auditor, String ipAddress, String sessionId, RevisionType type) {}

    public Page<UserRevisionEntry> findAllUserRevisions(AppUserFilter filter, Pageable pageable, String sortField, String dir) {
        AuditReader reader = AuditReaderFactory.get(em);
        var entries = new ArrayList<UserRevisionEntry>();
        for (AppUser u : appUserRepository.findAll()) {
            @SuppressWarnings("unchecked")
            var rows = (List<Object[]>) reader.createQuery()
                    .forRevisionsOfEntity(AppUser.class, false, true)
                    .add(AuditEntity.id().eq(u.getId()))
                    .addOrder(AuditEntity.revisionNumber().asc())
                    .getResultList();
            for (Object[] row : rows) {
                AppUser snapshot = (AppUser) row[0];
                AuditRevision rev = (AuditRevision) row[1];
                RevisionType type = (RevisionType) row[2];
                if (filter != null) {
                    if (filter.getUsername() != null && !snapshot.getUsername().toLowerCase().contains(filter.getUsername().toLowerCase())) continue;
                    if (filter.getFirstName() != null && !snapshot.getFirstName().toLowerCase().contains(filter.getFirstName().toLowerCase())) continue;
                    if (filter.getLastName() != null && !snapshot.getLastName().toLowerCase().contains(filter.getLastName().toLowerCase())) continue;
                    if (filter.getEmail() != null && !snapshot.getEmail().toLowerCase().contains(filter.getEmail().toLowerCase())) continue;
                    if (filter.getEnabled() != null && !Objects.equals(snapshot.isEnabled(), filter.getEnabled())) continue;
                }
                entries.add(new UserRevisionEntry(
                        snapshot.getId(), snapshot.getUsername(), snapshot.getFirstName(), snapshot.getLastName(), snapshot.getEmail(),
                        snapshot.isEnabled(), rev.getId(), rev.getTimestamp(), rev.getUsername(), rev.getIpAddress(), rev.getSessionId(), type
                ));
            }
        }
        Comparator<UserRevisionEntry> cmp;
        if ("revisionId".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::revisionId);
        else if ("revTimestamp".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::revTimestamp);
        else if ("username".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::username, String.CASE_INSENSITIVE_ORDER);
        else if ("email".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::email, String.CASE_INSENSITIVE_ORDER);
        else if ("auditor".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::auditor, String.CASE_INSENSITIVE_ORDER);
        else if ("ipAddress".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::ipAddress, String.CASE_INSENSITIVE_ORDER);
        else if ("sessionId".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::sessionId, String.CASE_INSENSITIVE_ORDER);
        else cmp = Comparator.comparing(UserRevisionEntry::revTimestamp);
        if ("desc".equalsIgnoreCase(dir)) cmp = cmp.reversed();
        entries.sort(cmp);
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), entries.size());
        var pageContent = start >= end ? List.<UserRevisionEntry>of() : entries.subList(start, end);
        return new PageImpl<>(pageContent, pageable, entries.size());
    }

    public static record AttrChange(String name, String oldVal, String newVal) {}
    public static record RoleChange(List<String> added, List<String> removed) {}
    public static record RevisionDiff(Long revisionId, Long revTimestamp, String auditor, String ipAddress, String sessionId,
                                      List<AttrChange> allChanges, List<AttrChange> changedOnly, RoleChange roleChange) {}

    public Page<RevisionDiff> userRevisionDiffs(Long userId, Pageable pageable) {
        AuditReader reader = AuditReaderFactory.get(em);
        @SuppressWarnings("unchecked")
        var rows = (List<Object[]>) reader.createQuery()
                .forRevisionsOfEntity(AppUser.class, false, true)
                .add(AuditEntity.id().eq(userId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        var diffs = new ArrayList<RevisionDiff>();
        for (int i = 1; i < rows.size(); i++) {
            AppUser a = (AppUser) rows.get(i-1)[0];
            AppUser b = (AppUser) rows.get(i)[0];
            AuditRevision rev = (AuditRevision) rows.get(i)[1];
            var all = new ArrayList<AttrChange>();
            var changed = new ArrayList<AttrChange>();
            all.add(diff("Nazwa użytkownika", a.getUsername(), b.getUsername(), changed));
            all.add(diff("Imię", a.getFirstName(), b.getFirstName(), changed));
            all.add(diff("Nazwisko", a.getLastName(), b.getLastName(), changed));
            all.add(diff("E-mail", a.getEmail(), b.getEmail(), changed));
            all.add(diff("Aktywny", String.valueOf(a.isEnabled()), String.valueOf(b.isEnabled()), changed));
            all.add(diff("Konto nie zablokowane", String.valueOf(a.isAccountNonLocked()), String.valueOf(b.isAccountNonLocked()), changed));
            all.add(diff("Konto nie wygasło", String.valueOf(a.isAccountNonExpired()), String.valueOf(b.isAccountNonExpired()), changed));
            all.add(diff("Poświadczenia nie wygasły", String.valueOf(a.isCredentialsNonExpired()), String.valueOf(b.isCredentialsNonExpired()), changed));
            all.add(diff("Zmiana hasła", String.valueOf(a.getPasswordChangedAt()), String.valueOf(b.getPasswordChangedAt()), changed));
            all.add(diff("Ostatnie logowanie", String.valueOf(a.getLastLoginAt()), String.valueOf(b.getLastLoginAt()), changed));
            all.add(diff("Nieudane logowania", String.valueOf(a.getFailedLoginAttempts()), String.valueOf(b.getFailedLoginAttempts()), changed));
            Set<String> ra = a.getRoles() == null ? Set.of() : a.getRoles().stream().map(r -> r.getName()).collect(Collectors.toSet());
            Set<String> rb = b.getRoles() == null ? Set.of() : b.getRoles().stream().map(r -> r.getName()).collect(Collectors.toSet());
            var added = rb.stream().filter(x -> !ra.contains(x)).sorted().toList();
            var removed = ra.stream().filter(x -> !rb.contains(x)).sorted().toList();
            var rchange = new RoleChange(added, removed);
            diffs.add(new RevisionDiff(rev.getId(), rev.getTimestamp(), rev.getUsername(), rev.getIpAddress(), rev.getSessionId(), all, changed, rchange));
        }
        diffs.sort(Comparator.comparing(RevisionDiff::revTimestamp));
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), diffs.size());
        var pageContent = start >= end ? List.<RevisionDiff>of() : diffs.subList(start, end);
        return new PageImpl<>(pageContent, pageable, diffs.size());
    }

    private static AttrChange diff(String name, String oldVal, String newVal, List<AttrChange> changedCollector) {
        AttrChange ac = new AttrChange(name, oldVal, newVal);
        if (!Objects.equals(oldVal, newVal)) changedCollector.add(ac);
        return ac;
    }

    public static String formatTs(Long ts){
        if (ts == null) return "-";
        var inst = Instant.ofEpochMilli(ts);
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(inst);
    }
}
