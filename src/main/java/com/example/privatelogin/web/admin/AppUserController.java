package com.example.privatelogin.web.admin;


import com.example.privatelogin.audit.evners.AuditRevision;
import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.dto.AppUserCreateDto;
import com.example.privatelogin.dto.AppUserFilter;
import com.example.privatelogin.dto.AppUserUpdateDto;
import com.example.privatelogin.dto.PageWindow;
import com.example.privatelogin.mapper.AppUserMapper;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.repository.RoleRepository;
import com.example.privatelogin.service.AppUserService;
import com.example.privatelogin.service.AuditService;
import com.example.privatelogin.service.PasswordService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/users")
public class AppUserController {
    private final AppUserService service;
    private final AppUserMapper mapper;
    private final PasswordService passwordService;
    private final RoleRepository roleRepository;
    private final AuditService auditService;
    private static final String EOL = System.lineSeparator();
    private final AppUserRepository appUserRepository;
    @PersistenceContext
    private EntityManager em;

    @GetMapping
    public String list(@ModelAttribute("filter") AppUserFilter filter,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "username") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        page = Math.max(page, 1);
        size = Math.max(Math.min(size, 100), 1);
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(direction, sort));
        Page<AppUser> users = service.findAll(filter, pageable);
        PageWindow window = PageWindow.of(page, users.getTotalPages(), 7);
        model.addAttribute("page", users);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sort);
        model.addAttribute("dir", direction.isAscending() ? "asc" : "desc");
        model.addAttribute("pageNumbers", window.getPageNumbers());
        model.addAttribute("hasLeftEllipsis", window.isHasLeftEllipsis());
        model.addAttribute("hasRightEllipsis", window.isHasRightEllipsis());
        return "admin/users/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new AppUserCreateDto());
        model.addAttribute("isEdit", false);
        model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
        return "admin/users/form";
    }

    @PostMapping
    public String create(@ModelAttribute("form") @Valid AppUserCreateDto form, BindingResult br, Model model) {
        if (!br.hasFieldErrors("username") && service.existsUsername(form.getUsername()))
            br.rejectValue("username", "unique", "Nazwa użytkownika jest już zajęta");
        if (!br.hasFieldErrors("email") && service.existsEmail(form.getEmail()))
            br.rejectValue("email", "unique", "Adres e-mail jest już używany");
        if (br.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
            return "admin/users/form";
        }
        AppUser entity = mapper.toEntity(form);
        Set<Long> ids = form.getRoleIds();
        if (ids != null && !ids.isEmpty()) entity.setRoles(new HashSet<>(roleRepository.findAllById(ids)));
        AppUser saved = service.save(entity);
        return "redirect:/admin/users/" + saved.getId();
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("user", service.findById(id));
        return "admin/users/details";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AppUser entity = service.findById(id);
        AppUserUpdateDto dto = mapper.toUpdateDto(entity);
        dto.setRoleIds(entity.getRoles().stream().map(Role::getId).collect(Collectors.toSet()));
        model.addAttribute("form", dto);
        model.addAttribute("isEdit", true);
        model.addAttribute("id", id);
        model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
        return "admin/users/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("form") @Valid AppUserUpdateDto form, BindingResult br, Model model) {
        if (!br.hasFieldErrors("username") && service.existsUsernameOther(form.getUsername(), id))
            br.rejectValue("username", "unique", "Nazwa użytkownika jest już zajęta");
        if (!br.hasFieldErrors("email") && service.existsEmailOther(form.getEmail(), id))
            br.rejectValue("email", "unique", "Adres e-mail jest już używany");
        if (br.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("id", id);
            model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
            return "admin/users/form";
        }
        AppUser entity = service.findById(id);
        if (form.getPassword() == null || form.getPassword().isBlank()) form.setPassword(null);
        mapper.updateEntityFromDto(form, entity);
        Set<Long> ids = form.getRoleIds();
        if (ids == null) ids = Set.of();
        entity.setRoles(new HashSet<>(roleRepository.findAllById(ids)));
        service.save(entity);
        return "redirect:/admin/users/{id}";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        service.delete(id);
        return "redirect:/admin/users";
    }

    // Historia — wszyscy
    @GetMapping("/history")
    public String historyAll(@ModelAttribute("filter") AppUserFilter filter,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(defaultValue = "revTimestamp") String sort,
                             @RequestParam(defaultValue = "desc") String dir,
                             Model model) {
        page = Math.max(page, 1);
        size = Math.max(Math.min(size, 100), 1);
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<AuditService.UserRevisionEntry> revs = auditService.findAllUserRevisions(filter, pageable, sort, dir);
        PageWindow window = PageWindow.of(page, revs.getTotalPages(), 9);
        model.addAttribute("page", revs);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("pageNumbers", window.getPageNumbers());
        model.addAttribute("hasLeftEllipsis", window.isHasLeftEllipsis());
        model.addAttribute("hasRightEllipsis", window.isHasRightEllipsis());
        return "admin/users/history-all";
    }

    // Historia — użytkownik
    @GetMapping("/{id}/history")
    public String historyUser(@PathVariable Long id,
                              @RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
        page = Math.max(page, 1);
        size = Math.max(Math.min(size, 100), 1);
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<AuditService.RevisionDiff> diffs = auditService.userRevisionDiffs(id, pageable);
        PageWindow window = PageWindow.of(page, diffs.getTotalPages(), 9);
        model.addAttribute("user", service.findById(id));
        model.addAttribute("page", diffs);
        model.addAttribute("size", size);
        model.addAttribute("pageNumbers", window.getPageNumbers());
        model.addAttribute("hasLeftEllipsis", window.isHasLeftEllipsis());
        model.addAttribute("hasRightEllipsis", window.isHasRightEllipsis());
        return "admin/users/history";
    }

    // Generator haseł
    @GetMapping(value = "/password/generate", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String generatePassword(@RequestParam(defaultValue = "16") int length) {
        return passwordService.generate(length);
    }

    // ------ WIDOK RAPORTÓW ------
    @GetMapping("/reports")
    public String reports(@RequestParam(required = false) List<String> roles,
                          @RequestParam(required = false) String rolesCsv,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        List<String> selected = mergeRoles(roles, rolesCsv);
        model.addAttribute("role", null); // legacy field
        model.addAttribute("roles", selected);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
        return "admin/users/reports";
    }

    private List<String> mergeRoles(List<String> roles, String rolesCsv) {
        var out = new ArrayList<String>();
        if (roles != null) out.addAll(roles);
        if (rolesCsv != null && !rolesCsv.isBlank()) {
            for (String s : rolesCsv.split(",")) {
                if (!s.isBlank()) out.add(s.trim());
            }
        }
        // normalizacja, unikat
        return out.stream().distinct().toList();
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

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }


    // ------ RAPORTY: aktywne konta z wieloma rolami i zakresem dat ------
    @GetMapping(value = "/report/active.csv", produces = "text/csv;charset=UTF-8")
    public void reportActiveCsv(@RequestParam(required = false) List<String> roles,
                                @RequestParam(required = false) String rolesCsv,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                HttpServletResponse resp,
                                Principal principal) throws Exception {

        // Nazwa użytkownika generującego raport
        final String generatedBy = (principal != null ? principal.getName() : "SYSTEM");

        // Znacznik czasu w czytelnym formacie
        final String generatedAt = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        // Nazwa pliku (UTF-8) + poprawny Content-Disposition
        final String downloadName = "raport-aktywne-konta.csv";
        final String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");

        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + encoded);
        resp.setCharacterEncoding("UTF-8");

        // Zbierz filtry
        List<String> selected = mergeRoles(roles, rolesCsv);
        LocalDateTime fromTs = (from != null ? from.atStartOfDay() : null);
        LocalDateTime toTs   = (to   != null ? to.atTime(23, 59, 59) : null);

        // Dane
        List<AppUser> users = service.findActiveFiltered(selected, fromTs, toTs);

        // Budowa CSV (separator: ;)
        StringBuilder sb = new StringBuilder();

        // (Opcjonalnie BOM dla Excel/Windows) -> odkomentuj, jeśli potrzebujesz
        // sb.append('\uFEFF');

        // Tytuł + meta
        sb.append("Raport;Aktywne konta").append('\n');
        sb.append("Wygenerowano;").append(generatedAt)
                .append(";Użytkownik;").append(escape(generatedBy)).append('\n');

        // Informacja o filtrach
        sb.append("Filtry;Role;").append(escape(String.join(",", selected)))
                .append(";Okres;").append(from != null ? from.toString() : "")
                .append("–").append(to != null ? to.toString() : "").append('\n');

        // Nagłówki danych
        sb.append("ID;Nazwa użytkownika;Imię;Nazwisko;E-mail;Aktywny;Role;Utworzony").append('\n');

        // Wiersze danych
        for (AppUser u : users) {
            String rolesStr = (u.getRoles() == null) ? "" :
                    u.getRoles().stream().map(Role::getName).sorted().collect(Collectors.joining(","));

            sb.append(u.getId()).append(';')
                    .append(escape(u.getUsername())).append(';')
                    .append(escape(u.getFirstName())).append(';')
                    .append(escape(u.getLastName())).append(';')
                    .append(escape(u.getEmail())).append(';')
                    .append(u.isEnabled()).append(';')
                    .append(escape(rolesStr)).append(';')
                    .append(u.getCreatedDate() == null ? "" : u.getCreatedDate()).append('\n');
        }

        resp.getWriter().write(sb.toString());
    }




    @GetMapping(value = "/report/active.xlsx")
    public void reportActiveXlsx(@RequestParam(required = false) List<String> roles,
                                 @RequestParam(required = false) String rolesCsv,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 HttpServletResponse resp,
                                 Principal principal) throws Exception {

        final String generatedBy = (principal != null ? principal.getName() : "SYSTEM");
        final String generatedAt = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        final String downloadName = "raport-aktywne-konta.xlsx";
        final String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + encoded);
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        List<String> selected = mergeRoles(roles, rolesCsv);
        LocalDateTime fromTs = (from != null ? from.atStartOfDay() : null);
        LocalDateTime toTs   = (to   != null ? to.atTime(23, 59, 59) : null);

        List<AppUser> users = service.findActiveFiltered(selected, fromTs, toTs);

        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            Sheet sh = wb.createSheet("AktywneKonta");

            // Style: tytuł i nagłówki
            Font titleFont = wb.createFont(); titleFont.setBold(true); titleFont.setFontHeightInPoints((short)14);
            CellStyle titleStyle = wb.createCellStyle(); titleStyle.setFont(titleFont);

            Font bold = wb.createFont(); bold.setBold(true);
            CellStyle header = wb.createCellStyle(); header.setFont(bold);

            // Rząd 0: tytuł (scalony)
            Row r0 = sh.createRow(0);
            Cell c0 = r0.createCell(0);
            c0.setCellValue("Raport: Aktywne konta");
            c0.setCellStyle(titleStyle);
            // scal od kolumny 0 do 7 (8 kolumn)
            sh.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            // Rząd 1: meta — data + użytkownik
            Row r1 = sh.createRow(1);
            r1.createCell(0).setCellValue("Wygenerowano");
            r1.createCell(1).setCellValue(generatedAt);
            r1.createCell(2).setCellValue("Użytkownik");
            r1.createCell(3).setCellValue(generatedBy);

            // Rząd 2: meta — filtry
            Row r2 = sh.createRow(2);
            r2.createCell(0).setCellValue("Filtry");
            r2.createCell(1).setCellValue("Role");
            r2.createCell(2).setCellValue(String.join(",", selected));
            r2.createCell(3).setCellValue("Okres");
            r2.createCell(4).setCellValue((from != null ? from.toString() : "") + "–" + (to != null ? to.toString() : ""));

            // Rząd 4: nagłówki danych
            Row h = sh.createRow(4);
            String[] cols = {"ID","Nazwa użytkownika","Imię","Nazwisko","E-mail","Aktywny","Role","Utworzony"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(header);
            }

            // Wiersze danych od rzędu 5
            int r = 5;
            for (AppUser u : users) {
                Row row = sh.createRow(r++);
                row.createCell(0).setCellValue(u.getId());
                row.createCell(1).setCellValue(nullSafe(u.getUsername()));
                row.createCell(2).setCellValue(nullSafe(u.getFirstName()));
                row.createCell(3).setCellValue(nullSafe(u.getLastName()));
                row.createCell(4).setCellValue(nullSafe(u.getEmail()));
                row.createCell(5).setCellValue(u.isEnabled());
                String rolesStr = (u.getRoles() == null) ? "" :
                        u.getRoles().stream().map(Role::getName).sorted().collect(Collectors.joining(","));
                row.createCell(6).setCellValue(rolesStr);
                row.createCell(7).setCellValue(u.getCreatedDate() == null ? "" : u.getCreatedDate().toString());
            }

            // Auto-width
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);

            wb.write(os);
        }
    }


    // ------ RAPORT: historia ról (Envers) z wieloma rolami i zakresem dat ------
    @GetMapping(value = "/report/history-roles.csv", produces = "text/csv;charset=UTF-8")
    public void reportHistoryRolesCsv(@RequestParam List<String> roles,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                      HttpServletResponse resp) throws Exception {
        String filename = URLEncoder.encode("raport-historia-rol.csv", StandardCharsets.UTF_8);
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        resp.setCharacterEncoding("UTF-8");

        long fromMs = from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long toMs = to.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        AuditReader reader = AuditReaderFactory.get(em);

        StringBuilder sb = new StringBuilder();
        sb.append("ID;Nazwa użytkownika;Miał rolę (dowolną z filtra) w okresie;Liczba rewizji z rolą;Role zgodne;Pierwsza data;Ostatnia data");

        List<AppUser> all = service.findAll(null, PageRequest.of(0, Integer.MAX_VALUE)).getContent();
        for (AppUser u : all) {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = (List<Object[]>) reader.createQuery()
                    .forRevisionsOfEntity(AppUser.class, false, true)
                    .add(AuditEntity.id().eq(u.getId()))
                    .add(AuditEntity.revisionProperty("timestamp").ge(fromMs))
                    .add(AuditEntity.revisionProperty("timestamp").le(toMs))
                    .addOrder(AuditEntity.revisionNumber().asc())
                    .getResultList();

            int count = 0;
            Long firstTs = null, lastTs = null;
            var matchedRoles = new TreeSet<String>();
            for (Object[] row : rows) {
                AppUser snap = (AppUser) row[0];
                AuditRevision rev = (AuditRevision) row[1];
                var snapRoles = snap.getRoles() == null ? Set.<String>of() : snap.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
                boolean hasAny = roles.stream().anyMatch(snapRoles::contains);
                if (hasAny) {
                    count++;
                    for (String rn : roles) if (snapRoles.contains(rn)) matchedRoles.add(rn);
                    if (firstTs == null || rev.getTimestamp() < firstTs) firstTs = rev.getTimestamp();
                    if (lastTs == null || rev.getTimestamp() > lastTs) lastTs = rev.getTimestamp();
                }
            }
            boolean had = count > 0;
            sb.append(u.getId()).append(';')
                    .append(escape(u.getUsername())).append(';')
                    .append(had).append(';')
                    .append(count).append(';')
                    .append(escape(String.join(",", matchedRoles))).append(';')
                    .append(firstTs == null ? "" : AuditService.formatTs(firstTs)).append(';')
                    .append(lastTs == null ? "" : AuditService.formatTs(lastTs)).append(EOL);
        }
        resp.getWriter().write(sb.toString());
    }

    @GetMapping(value = "/report/history-roles.xlsx")
    public void reportHistoryRolesXlsx(@RequestParam List<String> roles,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                       HttpServletResponse resp) throws Exception {
        String filename = URLEncoder.encode("raport-historia-rol.xlsx", StandardCharsets.UTF_8);

        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        long fromMs = from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long toMs = to.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        AuditReader reader = AuditReaderFactory.get(em);

        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            Sheet sh = wb.createSheet("HistoriaRol");
            Font bold = wb.createFont();
            bold.setBold(true);
            CellStyle header = wb.createCellStyle();
            header.setFont(bold);
            String[] cols = {"ID", "Nazwa użytkownika", "Miał rolę", "Liczba rewizji", "Role zgodne", "Pierwsza data", "Ostatnia data"};
            Row h = sh.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(header);
            }

            int r = 1;
            List<AppUser> all = service.findAll(null, PageRequest.of(0, Integer.MAX_VALUE)).getContent();
            for (AppUser u : all) {
                @SuppressWarnings("unchecked")
                List<Object[]> rows = (List<Object[]>) reader.createQuery()
                        .forRevisionsOfEntity(AppUser.class, false, true)
                        .add(AuditEntity.id().eq(u.getId()))
                        .add(AuditEntity.revisionProperty("timestamp").ge(fromMs))
                        .add(AuditEntity.revisionProperty("timestamp").le(toMs))
                        .addOrder(AuditEntity.revisionNumber().asc())
                        .getResultList();

                int count = 0;
                Long firstTs = null, lastTs = null;
                var matchedRoles = new TreeSet<String>();
                for (Object[] row : rows) {
                    AppUser snap = (AppUser) row[0];
                    AuditRevision rev = (AuditRevision) row[1];
                    var snapRoles = snap.getRoles() == null ? Set.<String>of() : snap.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
                    boolean hasAny = roles.stream().anyMatch(snapRoles::contains);
                    if (hasAny) {
                        count++;
                        for (String rn : roles) if (snapRoles.contains(rn)) matchedRoles.add(rn);
                        if (firstTs == null || rev.getTimestamp() < firstTs) firstTs = rev.getTimestamp();
                        if (lastTs == null || rev.getTimestamp() > lastTs) lastTs = rev.getTimestamp();
                    }
                }
                Row row = sh.createRow(r++);
                row.createCell(0).setCellValue(u.getId());
                row.createCell(1).setCellValue(nullSafe(u.getUsername()));
                row.createCell(2).setCellValue(count > 0);
                row.createCell(3).setCellValue(count);
                row.createCell(4).setCellValue(String.join(",", matchedRoles));
                row.createCell(5).setCellValue(firstTs == null ? "" : AuditService.formatTs(firstTs));
                row.createCell(6).setCellValue(lastTs == null ? "" : AuditService.formatTs(lastTs));
            }
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }


    /**
     * Wyświetla szczegóły rewizji użytkownika.
     * @param id ID użytkownika
     * @param rev numer rewizji
     * @param changedOnly czy ukryć niezmienione atrybuty/role
     */
    @GetMapping("/{id}/revision/{rev}")
    public String userRevisionDetails(@PathVariable Long id,
                                      @PathVariable Long rev,
                                      @RequestParam(name="changedOnly", defaultValue="false") boolean changedOnly,
                                      Model model) {
        AuditService.RevisionDetail det = auditService.getUserRevisionDetail(id, rev);
        AppUser user = appUserRepository.findById(id).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("det", det);
        model.addAttribute("changedOnly", changedOnly);
        return "admin/users/revision";
    }

    /**
     * Eksport szczegółów rewizji do PDF.
     *//*
    @GetMapping("/{id}/revision/{rev}/export.pdf")
    public void exportRevisionPdf(@PathVariable Long id,
                                  @PathVariable Long rev,
                                  @RequestParam(name="changedOnly", defaultValue="false") boolean changedOnly,
                                  HttpServletResponse resp) throws Exception {
        RevisionDetail det = auditService.getUserRevisionDetail(id, rev);
        resp.setContentType("application/pdf");
        String filename = URLEncoder.encode("szczegoly-rewizji-"+id+"-"+rev+".pdf", StandardCharsets.UTF_8).replace("+","%20");
        resp.setHeader("Content-Disposition", "attachment; filename=""+filename+""; filename*=UTF-8''"+filename);
        com.lowagie.text.Document doc = new Document();
        com.lowagie.text.pdf.PdfWriter.getInstance(doc, resp.getOutputStream());
        doc.open();
        doc.add(new com.lowagie.text.Paragraph("Szczegóły rewizji (ID="+det.revisionId()+")"));
        com.lowagie.text.pdf.PdfPTable tbl = new com.lowagie.text.pdf.PdfPTable(3);
        tbl.addCell("Atrybut"); tbl.addCell("Stara wartość"); tbl.addCell("Nowa wartość");
        for (var a : det.attributes()) { if (changedOnly && !a.changed()) continue; tbl.addCell(a.name()); tbl.addCell(a.oldVal()==null?"":a.oldVal()); tbl.addCell(a.newVal()==null?"":a.newVal()); }
        doc.add(tbl);
        // Role (tylko added/removed jeśli changedOnly)
        java.util.Set<String> oldR = new java.util.TreeSet<>(det.rolesOld());
        java.util.Set<String> newR = new java.util.TreeSet<>(det.rolesNew());
        java.util.Set<String> added = new java.util.TreeSet<>(newR); added.removeAll(oldR);
        java.util.Set<String> removed = new java.util.TreeSet<>(oldR); removed.removeAll(newR);
        doc.add(new com.lowagie.text.Paragraph("Poprzednie: " + (changedOnly ? String.join(",", removed) : String.join(",", det.rolesOld()))));
        doc.add(new com.lowagie.text.Paragraph("Bieżące: " + (changedOnly ? String.join(",", added) : String.join(",", det.rolesNew()))));
        doc.close();
    }*/

    /**
     * Eksport szczegółów rewizji do XLSX.
     */
    @GetMapping("/{id}/revision/{rev}/export.xlsx")
    public void exportRevisionXlsx(@PathVariable Long id,
                                   @PathVariable Long rev,
                                   @RequestParam(name="changedOnly", defaultValue="false") boolean changedOnly,
                                   HttpServletResponse resp) throws Exception {
        AuditService.RevisionDetail det = auditService.getUserRevisionDetail(id, rev);
        String filename = URLEncoder.encode("szczegoly-rewizji-"+id+"-"+rev+".xlsx", StandardCharsets.UTF_8).replace("+","%20");
        resp.setHeader(
                "Content-Disposition",
                "attachment; filename=\"" + filename + "\"; filename*=UTF-8''" + filename
        );
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            var sh = wb.createSheet("Rewizja"); int r=0;
            var row0 = sh.createRow(r++); row0.createCell(0).setCellValue("Szczegóły rewizji"); row0.createCell(1).setCellValue(det.revisionId());
            var h = sh.createRow(r++); h.createCell(0).setCellValue("Atrybut"); h.createCell(1).setCellValue("Stara wartość"); h.createCell(2).setCellValue("Nowa wartość");
            for (var a : det.attributes()) { if (changedOnly && !a.changed()) continue; var rr = sh.createRow(r++); rr.createCell(0).setCellValue(a.name()); rr.createCell(1).setCellValue(a.oldVal()==null?"":a.oldVal()); rr.createCell(2).setCellValue(a.newVal()==null?"":a.newVal()); }
            java.util.Set<String> oldR = new java.util.TreeSet<>(det.rolesOld());
            java.util.Set<String> newR = new java.util.TreeSet<>(det.rolesNew());
            java.util.Set<String> added = new java.util.TreeSet<>(newR); added.removeAll(oldR);
            java.util.Set<String> removed = new java.util.TreeSet<>(oldR); removed.removeAll(newR);
            var rOld = sh.createRow(r++); rOld.createCell(0).setCellValue("Role (poprzednie)"); rOld.createCell(1).setCellValue(changedOnly?String.join(",", removed):String.join(",", det.rolesOld()));
            var rNew = sh.createRow(r++); rNew.createCell(0).setCellValue("Role (bieżące)"); rNew.createCell(1).setCellValue(changedOnly?String.join(",", added):String.join(",", det.rolesNew()));
            for (int i=0;i<3;i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }
}
