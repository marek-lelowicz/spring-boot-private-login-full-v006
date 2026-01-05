package com.example.privatelogin.service;


import com.example.privatelogin.audit.evners.AuditRevision;
import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.dto.RoleChangeEntry;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.repository.RoleRepository;
import com.example.privatelogin.util.DateFormats;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.util.StringUtils.hasText;

@Service
@RequiredArgsConstructor
public class RoleAuditService {
    private final AppUserRepository users;
    private final RoleRepository roles;
    @PersistenceContext private EntityManager em;

    public List<String> allUsernames(){
        return users.findAll().stream().map(AppUser::getUsername).sorted().toList();
    }

    public List<AppUser> allAppUser(){
        return users.findAll();
    }
    public List<String> allRoleNames(){
        return roles.findAll().stream().map(Role::getName).sorted().toList();
    }
    private final String EOL = System.lineSeparator();

    /**
     * Zwraca zmiany ról (dodanie/odebranie) dla filtra user/role, posortowane malejąco po rewizji.
     */
    public Page<RoleChangeEntry> findRoleChanges(String username, String roleName, Pageable pageable){
        AuditReader reader = AuditReaderFactory.get(em);
        List<RoleChangeEntry> result = new ArrayList<>();

        if(!hasText(username) || !hasText(roleName)) return new PageImpl<>(result);

        List<AppUser> scope = (username != null && !username.isBlank())
                ? users.findByUsername(username).map(List::of).orElseGet(List::of)
                : users.findAll();

        for (AppUser u : scope){
            List<Number> revs = reader.getRevisions(AppUser.class, u.getId());
            revs.sort(Comparator.comparingLong(Number::longValue));
            Set<String> prevRoles = null;
            for (Number rnum : revs){
                Long revId = rnum.longValue();
                AppUser snap = reader.find(AppUser.class, u.getId(), revId);
                Set<String> curRoles = snap.getRoles()==null? Set.of() : snap.getRoles().stream().map(Role::getName).collect(Collectors.toCollection(TreeSet::new));
                if (prevRoles != null){
                    Set<String> added = new TreeSet<>(curRoles); added.removeAll(prevRoles);
                    Set<String> removed = new TreeSet<>(prevRoles); removed.removeAll(curRoles);
                    for (String rn : added){
                        if (roleName==null || roleName.isBlank() || rn.equals(roleName)){
                            result.add(buildEntry(reader, revId, u.getUsername(), rn, true, u.getId()));
                        }
                    }
                    for (String rn : removed){
                        if (roleName==null || roleName.isBlank() || rn.equals(roleName)){
                            result.add(buildEntry(reader, revId, u.getUsername(), rn, false, u.getId()));
                        }
                    }
                }
                prevRoles = curRoles;
            }
        }
        // sort desc by revisionId
        result.sort(Comparator.comparing(RoleChangeEntry::getRevisionId).reversed());
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), result.size());
        List<RoleChangeEntry> content = start <= end ? result.subList(start, end) : List.of();
        return new PageImpl<>(content, pageable, result.size());
    }

    private RoleChangeEntry buildEntry(AuditReader reader, Long revId, String username, String rn, boolean added, Long id){
        AuditRevision rev = reader.findRevision(AuditRevision.class, revId);
        String date = DateFormats.formatYMD(Date.from(java.time.Instant.ofEpochMilli(rev.getTimestamp())));
        String operator = rev.getUsername()!=null? rev.getUsername():"";
        return RoleChangeEntry.builder()
                .revisionId(revId)
                .date(date)
                .operator(operator)
                .operation(added?"DODANO rolę":"USUNIĘTO rolę")
                .roleName(rn)
                .username(username)
                .userId(id)
                .build();
    }

    // --- Eksporty ---
    public void exportCsv(Page<RoleChangeEntry> page, String title, String executedBy, Map<String,String> criteria, OutputStream os) throws Exception {

       // BOM (EF BB BF) przed treścią CSV
        os.write(new byte[] {(byte)0xEF, (byte)0xBB, (byte)0xBF});

        var sb = new StringBuilder();

        // Metadane (2 kolumny: nazwa; wartość)
        sb.append("Tytuł;"+escape(title)).append(EOL);
        sb.append("Wykonał;"+escape(executedBy)).append(EOL);
        sb.append("Data;"+escape(DateFormats.formatYMD(java.time.LocalDate.now()))).append(EOL);
        sb.append("Kryteria; (");
        for (var e : criteria.entrySet()) sb.append(escape(e.getKey())+":"+escape(e.getValue())+";");
        sb.append(")").append(EOL);
        // Header
        sb.append("Nr rewizji;Data;Operator;Operacja;Rola;Użytkownik;Szczegóły").append(EOL);
        for (var rc : page.getContent()){
            sb.append(rc.getRevisionId()).append(';')
              .append(escape(rc.getDate())).append(';')
              .append(escape(rc.getOperator())).append(';')
              .append(escape(rc.getOperation())).append(';')
              .append(escape(rc.getRoleName())).append(';')
              .append(escape(rc.getUsername())).append(';')
              .append(escape("/admin/users/"+rc.getUsername()+"/revision/"+rc.getRevisionId()))
              .append(EOL);
        }

       os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    public void exportXlsx(Page<RoleChangeEntry> page, String title, String executedBy, Map<String,String> criteria, OutputStream os) throws Exception {
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook()){
            var sh = wb.createSheet("Zmiany ról");
            int r=0;
            var bold = wb.createFont(); bold.setBold(true);
            var header = wb.createCellStyle(); header.setFont(bold);
            var grey = wb.createCellStyle(); grey.setFont(bold);
            var fill = org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND;
            grey.setFillPattern(fill); grey.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());

            // Metadane 2 kolumny
            var m1 = sh.createRow(r++); m1.createCell(0).setCellValue("Tytuł"); m1.getCell(0).setCellStyle(boldStyle(wb)); m1.createCell(1).setCellValue(title);
            var m2 = sh.createRow(r++); m2.createCell(0).setCellValue("Wykonał"); m2.getCell(0).setCellStyle(boldStyle(wb)); m2.createCell(1).setCellValue(executedBy);
            var m3 = sh.createRow(r++); m3.createCell(0).setCellValue("Data"); m3.getCell(0).setCellStyle(boldStyle(wb)); m3.createCell(1).setCellValue(DateFormats.formatYMD(java.time.LocalDate.now()));
            var m4 = sh.createRow(r++); m4.createCell(0).setCellValue("Kryteria"); m4.getCell(0).setCellStyle(boldStyle(wb));
            for (var e : criteria.entrySet()){
                var row = sh.createRow(r++); row.createCell(0).setCellValue(e.getKey()); row.createCell(1).setCellValue(e.getValue());
            }
            r++;
            // Header row (szary, pogrubiony) + zamrożenie wiersza
            var h = sh.createRow(r++);
            String[] cols = {"Nr rewizji","Data","Operator","Operacja","Rola","Użytkownik","Szczegóły"};
            for (int i=0;i<cols.length;i++){ var c=h.createCell(i); c.setCellValue(cols[i]); c.setCellStyle(grey); }
            sh.createFreezePane(0, r); // sticky header

            for (var rc : page.getContent()){
                var rr = sh.createRow(r++);
                rr.createCell(0).setCellValue(rc.getRevisionId());
                rr.createCell(1).setCellValue(rc.getDate());
                rr.createCell(2).setCellValue(rc.getOperator());
                rr.createCell(3).setCellValue(rc.getOperation());
                rr.createCell(4).setCellValue(rc.getRoleName());
                rr.createCell(5).setCellValue(rc.getUsername());
                rr.createCell(6).setCellValue("/admin/users/"+rc.getUsername()+"/revision/"+rc.getRevisionId());
            }
            for (int i=0;i<7;i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }

    private org.apache.poi.ss.usermodel.CellStyle boldStyle(org.apache.poi.xssf.usermodel.XSSFWorkbook wb){
        var b = wb.createFont(); b.setBold(true);
        var s = wb.createCellStyle(); s.setFont(b); return s;
    }

    private String escape(String s) {
        if (s == null) return "";
        // zamiana podwójnego cudzysłowu na pojedynczy, żeby nie kolidować z quotingiem CSV
        String v = s.replace("\"", "'");

        // jeśli wartość ma separator CSV lub newline/CR -> opakuj w cudzysłowy
        if (v.contains(";") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v + "\"";
        }
        return v;
    }
}
