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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toCollection;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final EntityManager em;
    private final AppUserRepository appUserRepository;

    public static record UserRevisionEntry(Long userId, String username, String firstName, String lastName,
                                           String email,
                                           Boolean enabled, Long revisionId, Long revTimestamp,
                                           String auditor, String ipAddress, String sessionId, RevisionType type) {
    }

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
                    if (filter.getUsername() != null && !snapshot.getUsername().toLowerCase().contains(filter.getUsername().toLowerCase()))
                        continue;
                    if (filter.getFirstName() != null && !snapshot.getFirstName().toLowerCase().contains(filter.getFirstName().toLowerCase()))
                        continue;
                    if (filter.getLastName() != null && !snapshot.getLastName().toLowerCase().contains(filter.getLastName().toLowerCase()))
                        continue;
                    if (filter.getEmail() != null && !snapshot.getEmail().toLowerCase().contains(filter.getEmail().toLowerCase()))
                        continue;
                    if (filter.getEnabled() != null && !Objects.equals(snapshot.isEnabled(), filter.getEnabled()))
                        continue;
                }
                entries.add(new UserRevisionEntry(
                        snapshot.getId(), snapshot.getUsername(), snapshot.getFirstName(), snapshot.getLastName(), snapshot.getEmail(),
                        snapshot.isEnabled(), rev.getId(), rev.getTimestamp(), rev.getUsername(), rev.getIpAddress(), rev.getSessionId(), type
                ));
            }
        }
        Comparator<UserRevisionEntry> cmp;
        if ("revisionId".equalsIgnoreCase(sortField)) cmp = Comparator.comparing(UserRevisionEntry::revisionId);
        else if ("revTimestamp".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::revTimestamp);
        else if ("username".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::username, String.CASE_INSENSITIVE_ORDER);
        else if ("email".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::email, String.CASE_INSENSITIVE_ORDER);
        else if ("auditor".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::auditor, String.CASE_INSENSITIVE_ORDER);
        else if ("ipAddress".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::ipAddress, String.CASE_INSENSITIVE_ORDER);
        else if ("sessionId".equalsIgnoreCase(sortField))
            cmp = Comparator.comparing(UserRevisionEntry::sessionId, String.CASE_INSENSITIVE_ORDER);
        else cmp = Comparator.comparing(UserRevisionEntry::revTimestamp);
        if ("desc".equalsIgnoreCase(dir)) cmp = cmp.reversed();
        entries.sort(cmp);
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), entries.size());
        var pageContent = start >= end ? List.<UserRevisionEntry>of() : entries.subList(start, end);
        return new PageImpl<>(pageContent, pageable, entries.size());
    }

    public static record AttrChange(String name, String oldVal, String newVal) {
    }

    public static record RoleChange(List<String> added, List<String> removed) {
    }

    public static record RevisionDiff(Long revisionId, Long revTimestamp, String auditor, String ipAddress,
                                      String sessionId,
                                      List<AttrChange> allChanges, List<AttrChange> changedOnly,
                                      RoleChange roleChange) {
    }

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
            AppUser a = (AppUser) rows.get(i - 1)[0];
            AppUser b = (AppUser) rows.get(i)[0];
            AuditRevision rev = (AuditRevision) rows.get(i)[1];
            var all = new ArrayList<AttrChange>();
            var changed = new ArrayList<AttrChange>();
            all.add(diff("Nazwa użytkownika", a.getUsername(), b.getUsername(), changed));
            all.add(diff("Imię", a.getFirstName(), b.getFirstName(), changed));
            all.add(diff("Nazwisko", a.getLastName(), b.getLastName(), changed));
            all.add(diff("E-mail", a.getEmail(), b.getEmail(), changed));
            all.add(diff("Aktywny", String.valueOf(a.isEnabled()), java.lang.String.valueOf(b.isEnabled()), changed));
            all.add(diff("Konto nie zablokowane", String.valueOf(a.isAccountNonLocked()), java.lang.String.valueOf(b.isAccountNonLocked()), changed));
            all.add(diff("Konto nie wygasło", String.valueOf(a.isAccountNonExpired()), java.lang.String.valueOf(b.isAccountNonExpired()), changed));
            all.add(diff("Poświadczenia nie wygasły", String.valueOf(a.isCredentialsNonExpired()), java.lang.String.valueOf(b.isCredentialsNonExpired()), changed));
            all.add(diff("Zmiana hasła", String.valueOf(a.getPasswordChangedAt()), java.lang.String.valueOf(b.getPasswordChangedAt()), changed));
            all.add(diff("Ostatnie logowanie", String.valueOf(a.getLastLoginAt()), java.lang.String.valueOf(b.getLastLoginAt()), changed));
            all.add(diff("Nieudane logowania", String.valueOf(a.getFailedLoginAttempts()), java.lang.String.valueOf(b.getFailedLoginAttempts()), changed));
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

    public static String formatTs(Long ts) {
        if (ts == null) return "-";
        var inst = Instant.ofEpochMilli(ts);
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(inst);
    }


    /**
     * Prosty rekord z różnicą atrybutu.
     */
    public static record AttrDiff(String name, String oldVal, String newVal, boolean changed) {
    }

    /**
     * Szczegóły rewizji użytkownika: metadane, typ rewizji, lista atrybutów i role (old/new).
     */

    // Rekord rozszerzony o nextRevisionId
    public static record RevisionDetail(
            Long userId,
            Long revisionId,
            Long prevRevisionId,
            Long nextRevisionId,
            RevisionType type,
            Long revTimestamp,
            String auditor,
            String ipAddress,
            String sessionId,
            List<AttrDiff> attributes,
            List<String> rolesOld, List<String> rolesNew) {
    }

    /**
     * Wiersz raportu historii ról.
     */
    public static record RoleTimelineRow(Long userId, String username, String role,
                                         Long revTimestamp, boolean present, boolean current, Integer rn) {
    }

    public List<RoleTimelineRow> buildRolesTimelineAddPreviousRevision(List<Long> userIds,
                                                                       LocalDateTime fromTs,
                                                                       LocalDateTime toTs,
                                                                       List<String> rolesFilter,
                                                                       List<AppUser> usersOrFilter) {
        var reader = AuditReaderFactory.get(em);
        List<RoleTimelineRow> out = new ArrayList<>();
        List<Integer> revsFiltered = new ArrayList<>();

        // filtr ról jako zbiór (opcjonalny)
        var filterSet = (rolesFilter == null || rolesFilter.isEmpty())
                ? null
                : new HashSet<>(rolesFilter);

        List<Integer> rvnsFilered = new ArrayList<>();

        for (AppUser u : usersOrFilter) {

            // pobierz listę rewizji użytkownika i posortuj
            List<Number> revs = reader.getRevisions(AppUser.class, u.getId());
            revs.sort(Comparator.comparingLong(Number::longValue));

            for (int i = 0; i < revs.size(); i++) {
                Number rn = revs.get(i);


                // znacznik czasu rewizji
                Long ts = reader.getRevisionDate(rn.intValue()).getTime();
                LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault());

                // zakres dat
                if (t.isBefore(fromTs) || t.isAfter(toTs)) continue;


                // bieżący snapshot (w rewizji rn)
                AppUser snap = reader.find(AppUser.class, u.getId(), rn);
                rvnsFilered.add(rn.intValue());

                // role "teraz"
                Set<String> rolesNow = (snap.getRoles() == null)
                        ? Set.of()
                        : snap.getRoles().stream()
                        .map(r -> r.getName())
                        .collect(toCollection(TreeSet::new));

                // filtr ról
                Set<String> rolesEffective = (filterSet == null)
                        ? rolesNow
                        : rolesNow.stream()
                        .filter(filterSet::contains)
                        .collect(toCollection(TreeSet::new));

                // dodaj wiersze dla "teraz"
                for (String role : rolesEffective) {
                    out.add(new RoleTimelineRow(u.getId(), u.getUsername(), role, ts, true, true, rn.intValue())); // current=true
                }
            } //dodano
            // koniec pętli dla rvisions dla użytkownika
            // znajdż najwcześniejszą
            // --- NOWOŚĆ: poprzedni snapshot (jeśli istnieje) ---

            System.out.println(revs);
            List<Integer> rnsAll = revs.stream().map(Number::intValue).toList();
            System.out.println(rnsAll);
            System.out.println(revsFiltered);
            int rn= 0;

            // szukaj porzedniej rewizji znajdz i element w kolekcji fitrowanej jeżeli nie istnieje ???????
            // szukaaj wczesniejszego elementu w kolekcji wszystkich rewizji dla użtkownika

             if (rn > 0) {
                Number prevRn = revs.get(rn - 1);
                Long prevTs = reader.getRevisionDate(prevRn.intValue()).getTime(); // czas poprzedniej rewizji
                AppUser prevSnap = reader.find(AppUser.class, u.getId(), prevRn);

                Set<String> rolesPrev = (prevSnap == null || prevSnap.getRoles() == null)
                        ? Set.of()
                        : prevSnap.getRoles().stream()
                        .map(r -> r.getName())
                        .collect(toCollection(TreeSet::new));

                Set<String> rolesPrevEffective = (filterSet == null)
                        ? rolesPrev
                        : rolesPrev.stream()
                        .filter(filterSet::contains)
                        .collect(toCollection(TreeSet::new));

                // dodaj wiersze dla "poprzedniej" rewizji
                for (String role : rolesPrevEffective) {
                    out.add(new RoleTimelineRow(u.getId(), u.getUsername(), role, prevTs, false, false, rn)); // current=false
                }

                // --- (OPCJONALNIE) delta: dodane/usunięte role między prev -> now ---
                // Użyteczne do wizualizacji zmiany "co się zmieniło" w tej rewizji.
                    /*Set<String> added = new TreeSet<>(rolesEffective);
                    added.removeAll(rolesPrevEffective);

                    Set<String> removed = new TreeSet<>(rolesPrevEffective);
                    removed.removeAll(rolesEffective);

                    for (String role : added) {
                        out.add(RoleTimelineRow.added(u.getId(), u.getUsername(), role, ts));   // jeśli masz taką fabrykę
                    }
                    for (String role : removed) {
                        out.add(RoleTimelineRow.removed(u.getId(), u.getUsername(), role, ts)); // jeśli masz taką fabrykę
                    }*/
            }
        }


        // sort: username, role, date
        out.sort(Comparator
                .comparing(RoleTimelineRow::username, Comparator.nullsLast(String::compareTo)).
                thenComparing(RoleTimelineRow::role).
                thenComparing(RoleTimelineRow::revTimestamp));

        return out;
    }

    /**
     * Buduje raport "czy użytkownik miał rolę" dla listy użytkowników i okresu czasu.
     * Jeśli rolesFilter jest puste/null — raport dla wszystkich ról.
     */
    public List<RoleTimelineRow> buildRolesTimeline(List<Long> userIds,
                                                    LocalDateTime fromTs,
                                                    LocalDateTime toTs,
                                                    List<String> rolesFilter,
                                                    List<AppUser> usersOrFilter) {
        var reader = AuditReaderFactory.get(em);
        List<RoleTimelineRow> out = new ArrayList<>();
        var filterSet = (rolesFilter == null || rolesFilter.isEmpty()) ? null : new HashSet<>(rolesFilter);
        for (AppUser u : usersOrFilter) {
            List<Number> revs = reader.getRevisions(AppUser.class, u.getId());
            revs.sort(Comparator.comparingLong(Number::longValue));
            for (Number rn : revs) {
                Long ts = reader.getRevisionDate(rn.intValue()).getTime();
                LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault());
                if (t.isBefore(fromTs) || t.isAfter(toTs)) continue;
                AppUser snap = reader.find(AppUser.class, u.getId(), rn);
                Set<String> rolesNow = snap.getRoles() == null ? Set.of() : snap.getRoles().stream().map(r -> r.getName()).collect(toCollection(TreeSet::new));
                Set<String> rolesEffective = filterSet == null ? rolesNow : rolesNow.stream().filter(filterSet::contains).collect(toCollection(TreeSet::new));
                for (String role : rolesEffective) {
                    out.add(new RoleTimelineRow(u.getId(), u.getUsername(), role, ts, true, true, rn.intValue()));
                }
            }
        }

        // sort: username, role, date
        out.sort(Comparator
                .comparing(RoleTimelineRow::username, Comparator.nullsLast(String::compareTo))
                .thenComparing(RoleTimelineRow::role)
                .thenComparing(RoleTimelineRow::revTimestamp));
        return out;
    }

    /**
     * Buduje szczegóły rewizji użytkownika.
     *
     * @param userId     ID użytkownika
     * @param revisionId numer rewizji
     * @return szczegóły rewizji
     */
    public RevisionDetail getUserRevisionDetail(Long userId, Long revisionId) {
        AuditReader reader = AuditReaderFactory.get(em);
        AppUser current = reader.find(AppUser.class, userId, revisionId);
        if (current == null)
            throw new IllegalArgumentException("Brak rewizji " + revisionId + " dla użytkownika " + userId);


        // Poprzednia i następna rewizja
        List<Number> revs = reader.getRevisions(AppUser.class, userId);
        revs.sort(Comparator.comparingLong(Number::longValue));

        Long prevId = null;
        Long nextId = null;

        for (int i = 0; i < revs.size(); i++) {
            long rn = revs.get(i).longValue();
            if (rn == revisionId) {
                if (i > 0) prevId = revs.get(i - 1).longValue();
                if (i < revs.size() - 1) nextId = revs.get(i + 1).longValue();
                break;
            }
        }

        AppUser previous = prevId != null ? reader.find(AppUser.class, userId, prevId) : null;
        // Fetch type (ADD/MOD/DEL)
        @SuppressWarnings("unchecked")
        List<Object[]> row = (List<Object[]>) reader.createQuery()
                .forRevisionsOfEntity(AppUser.class, false, true)
                .add(AuditEntity.id().eq(userId))
                .add(AuditEntity.revisionNumber().eq(revisionId))
                .getResultList();
        RevisionType type = row.isEmpty() ? RevisionType.MOD : (RevisionType) row.get(0)[2];
        // Build diffs
        List<AttrDiff> diffs = new ArrayList<>();
        diffs.add(diff("Nazwa użytkownika", previous == null ? null : previous.getUsername(), current.getUsername()));
        diffs.add(diff("Imię", previous == null ? null : previous.getFirstName(), current.getFirstName()));
        diffs.add(diff("Nazwisko", previous == null ? null : previous.getLastName(), current.getLastName()));
        diffs.add(diff("E-mail", previous == null ? null : previous.getEmail(), current.getEmail()));
        diffs.add(diff("Aktywny", previous == null ? null : String.valueOf(previous.isEnabled()), java.lang.String.valueOf(current.isEnabled())));

        // ... istniejące diffs.add(...) dla: username, firstName, lastName, email, enabled

        diffs.add(diff("Konto nie zablokowane",
                previous == null ? null : String.valueOf(previous.isAccountNonLocked()),
                String.valueOf(current.isAccountNonLocked())));

        diffs.add(diff("Konto nie wygasło",
                previous == null ? null : String.valueOf(previous.isAccountNonExpired()),
                String.valueOf(current.isAccountNonExpired())));

        diffs.add(diff("Poświadczenia nie wygasły",
                previous == null ? null : String.valueOf(previous.isCredentialsNonExpired()),
                String.valueOf(current.isCredentialsNonExpired())));

        // Poniższe wstaw tylko jeśli takie pola istnieją w Twojej encji AppUser:
        diffs.add(diff("Zmiana hasła",
                previous == null ? null : String.valueOf(previous.getPasswordChangedAt()),
                String.valueOf(current.getPasswordChangedAt())));

        diffs.add(diff("Ostatnie logowanie",
                previous == null ? null : String.valueOf(previous.getLastLoginAt()),
                String.valueOf(current.getLastLoginAt())));

        diffs.add(diff("Nieudane logowania",
                previous == null ? null : String.valueOf(previous.getFailedLoginAttempts()),
                String.valueOf(current.getFailedLoginAttempts())));

        // (opcjonalnie) jeśli masz pole createdAt:
        diffs.add(diff("Utworzony",
                previous == null ? null : String.valueOf(previous.getCreatedDate()),
                String.valueOf(current.getCreatedDate())));

        // Roles
        List<String> oldRole = previous == null || previous.getRoles() == null ? List.of() : previous.getRoles().stream().map(r -> r.getName()).sorted().toList();
        List<String> newRole = current.getRoles() == null ? List.of() : current.getRoles().stream().map(r -> r.getName()).sorted().toList();
        // Dummy audit revision metadata (timestamp/auditor/ip/session) — można podłączyć własną encję rewizyjną
        Long ts = reader.getRevisionDate(revisionId).getTime();
        String auditor = "AUDITOR";
        String ip = "127.0.0.1";
        String session = "SESSION";

        return new RevisionDetail(userId, revisionId, prevId, nextId, type, ts, auditor, ip, session, diffs, oldRole, newRole);
    }

    private AttrDiff diff(String name, String oldV, String newV) {
        boolean ch = !Objects.equals(oldV, newV);
        return new AttrDiff(name, oldV, newV, ch);
    }

    /**
     * Ustala zakres czasu zgodnie z regułami.
     */
    public static Map.Entry<LocalDateTime, LocalDateTime> resolveRange(LocalDate from, LocalDate to) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start, end;
        if (from == null && to == null) {
            start = now.minusMonths(3);
            end = now;
        } else if (from != null && to == null) {
            start = from.atStartOfDay();
            end = now;
        } else if (from == null && to != null) {
            end = to.atTime(23, 59, 59);
            start = end.minusMonths(3);
        } else {
            start = from.atStartOfDay();
            end = to.atTime(23, 59, 59);
        }
        return new AbstractMap.SimpleEntry<>(start, end);
    }

    /**
     * Format daty do yyyy-MM-dd HH:mm:ss.
     */
    public static String fmt(Long ts) {
        if (ts == null) return "-";
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), ZoneId.systemDefault()));
    }


}
