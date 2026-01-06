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
import com.example.privatelogin.service.AdminUserService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Instant;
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
    private static final DateTimeFormatter DTF_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DTF_TS = DateTimeFormatter.ofPattern("yyyy-MM-dd-ss");
    private final AppUserService service;
    private final AppUserMapper mapper;
    private final PasswordService passwordService;
    private final RoleRepository roleRepository;
    private final AuditService auditService;
    private final AdminUserService adminUserService;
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

    @GetMapping("/{id}/edit-roles")
    //@PreAuthorize("hasAnyRole('ADMIN','PRIVILAGE_ADMIN')")
    public String editRoles (@PathVariable("id") Long id, Model model){
        AppUser u = adminUserService.getUserOrThrow(id);
        List<Role> roles = adminUserService.listActiveRoles();
        model.addAttribute("user", u);
        model.addAttribute("allRoles", roles);
        return "admin/users/edit-roles";
    }

    @PostMapping("/{id}/edit-roles")
    //@PreAuthorize("hasAnyRole('ADMIN','PRIVILAGE_ADMIN')")
    public String saveRoles (@PathVariable("id") Long id,
                             @RequestParam(name = "roles", required = false) List < String > roleNames,
                             Authentication auth,
                             RedirectAttributes ra){
        if (roleNames == null) roleNames = Collections.emptyList();
        try {
            adminUserService.updateUserRoles(id, roleNames, auth);
            ra.addFlashAttribute("message", "Zapisano role uzytkownika.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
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
        model.addAttribute("allUsers", appUserRepository.findAllByOrderByUsernameAsc());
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


    /**
     * Uniwersalny formater daty utworzenia użytkownika (yyyy-MM-dd).
     */
    private String formatCreatedDate(Object createdDate) {
        if (createdDate == null) return "";
        if (createdDate instanceof LocalDate ld) {
            return ld.format(DTF_DATE);
        } else if (createdDate instanceof LocalDateTime ldt) {
            return ldt.toLocalDate().format(DTF_DATE);
        } else if (createdDate instanceof java.util.Date d) {
            return Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate().format(DTF_DATE);
        } else {
            String s = createdDate.toString();
            return s.length() >= 10 ? s.substring(0, 10) : s;
        }
    }

    /**
     * XLSX: historia ról (pokazuje czy użytkownik miał rolę w rewizji w okresie).
     * Dodano: metadane (2 kol.), nagłówki (szare + pogrubione), zamrożenie, timestamp w nazwie, format daty yyyy-MM-dd.
     */
    @GetMapping("/report/history-roles.xlsx")
    public void historyRolesXlsx(@RequestParam(required = false) List<Long> users,
                                 @RequestParam(required = false) List<String> roles,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 HttpServletResponse resp) throws Exception {
        var range = AuditService.resolveRange(from, to);
        LocalDateTime fromTs = range.getKey();
        LocalDateTime toTs = range.getValue();
        List<AppUser> ordered = (users == null || users.isEmpty())
                ? this.appUserRepository.findAllByOrderByUsernameAsc()
                : this.appUserRepository.findAllByIdInOrderByUsernameAsc(users);
        var rows = auditService.buildRolesTimelineAddPreviousRevision(users, fromTs, toTs, roles, ordered);

        final String ts = LocalDateTime.now().format(DTF_TS);
        String downloadName = "historia-rol-" + ts + ".xlsx";
        String fname = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + fname);
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            CreationHelper ch = wb.getCreationHelper();
            Sheet sh = wb.createSheet("HistoriaRól");

            // style
            Font fTitle = wb.createFont();
            fTitle.setBold(true);
            fTitle.setFontHeightInPoints((short) 14);
            CellStyle stTitle = wb.createCellStyle();
            stTitle.setFont(fTitle);
            Font fLbl = wb.createFont();
            fLbl.setBold(true);
            CellStyle stLbl = wb.createCellStyle();
            stLbl.setFont(fLbl);
            CellStyle stVal = wb.createCellStyle();
            short dfDate = ch.createDataFormat().getFormat("yyyy-mm-dd");
            CellStyle stDate = wb.createCellStyle();
            stDate.setDataFormat(dfDate);
            Font fHead = wb.createFont();
            fHead.setBold(true);
            CellStyle stHead = wb.createCellStyle();
            stHead.setFont(fHead);
            stHead.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            stHead.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            stHead.setBorderBottom(BorderStyle.THIN);
            stHead.setBorderTop(BorderStyle.THIN);
            stHead.setBorderLeft(BorderStyle.THIN);
            stHead.setBorderRight(BorderStyle.THIN);

            int r = 0;
            Row r0 = sh.createRow(r++);
            Cell c0 = r0.createCell(0);
            c0.setCellValue("Historia ról (Envers)");
            c0.setCellStyle(stTitle);
            sh.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));

            // Metadane (2 kolumny)
            Row r1 = sh.createRow(r++);
            r1.createCell(0).setCellValue("Użytkownik");
            r1.getCell(0).setCellStyle(stLbl);
            String generatedBy = Optional.ofNullable(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()).map(a -> a.getName()).orElse("SYSTEM");
            r1.createCell(1).setCellValue(generatedBy);
            r1.getCell(1).setCellStyle(stVal);

            Row r2 = sh.createRow(r++);
            r2.createCell(0).setCellValue("Data wykonania");
            r2.getCell(0).setCellStyle(stLbl);
            Cell cDate = r2.createCell(1);
            cDate.setCellValue(java.sql.Date.valueOf(LocalDate.now()));
            cDate.setCellStyle(stDate);

            // Wiersz nagłówka sekcji „Kryteria”
            Row r3 = sh.createRow(r++);
            Cell c30 = r3.createCell(0);
            c30.setCellValue("Kryteria");
            c30.setCellStyle(stLbl);

      /*      Zakres dat
            Row r4 = sh.createRow(r++);
            r4.createCell(0).setCellValue("Zakres");
            String zakresVal = String.format("%s–%s",
                    from != null ? from.format(DTF_DATE) : "",
                    to != null ? to.format(DTF_DATE) : "");
            Cell c41 = r4.createCell(1);
            c41.setCellValue(zakresVal);
            c41.setCellStyle(stVal);
            r4.getCell(0).setCellStyle(stLbl);*/


            // Zakres dat
            Row r4 = sh.createRow(r++);
            r4.createCell(0).setCellValue("Zakres");

            // Załóżmy: from/to = LocalDate (lub LocalDateTime toLocalDate())
            // DTF_DATE już zdefiniowany: DateTimeFormatter.ofPattern("yyyy-MM-dd")

            String fromStr = (from != null) ? from.format(DTF_DATE) : "";
            String toStr = (to != null) ? to.format(DTF_DATE) : "";

            String zakresVal;
            if (fromStr.isEmpty() && toStr.isEmpty()) {
                zakresVal = "brak";
            } else if (!fromStr.isEmpty() && !toStr.isEmpty()) {
                zakresVal = String.format("%s–%s", fromStr, toStr);
            } else {
                // tylko jedna granica
                zakresVal = !fromStr.isEmpty() ? fromStr : toStr;
            }

            Cell c41 = r4.createCell(1);
            c41.setCellValue(zakresVal);
            c41.setCellStyle(stVal);

            r4.getCell(0).setCellStyle(stLbl);


            // Użytkownicy (ID-y)
            Row r5 = sh.createRow(r++);
            r5.createCell(0).setCellValue("Użytkownicy");
           /* String usersVal = (users == null || users.isEmpty()) ? "(brak)"
                    : users.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));*/
            List<String> usersNames = (users == null || users.isEmpty()) ? List.of()
                    : users.stream().map(this.appUserRepository::findById).filter(Optional::isPresent).map(Optional::get).map(AppUser::getUsername).toList();
            Cell c51 = r5.createCell(1);
            c51.setCellValue(usersNames.isEmpty() ? "(brak)": String.join(", ", usersNames));
            c51.setCellStyle(stVal);
            r5.getCell(0).setCellStyle(stLbl);

            // Role
            Row r6 = sh.createRow(r++);
            r6.createCell(0).setCellValue("Role");
            String rolesVal = (roles == null || roles.isEmpty()) ? "(brak)" : String.join(",", roles);
            Cell c61 = r6.createCell(1);
            c61.setCellValue(rolesVal);
            c61.setCellStyle(stVal);
            r6.getCell(0).setCellStyle(stLbl);

            // Auto-size dla dwóch kolumn z kryteriami
            sh.autoSizeColumn(0);
            sh.autoSizeColumn(1);

            r++; // pusta

            // Nagłówki tabeli
            String[] cols = {"Użytkownik", "ID", "Rola", "Data", "Status"};
            int headerRow = r;
            Row h = sh.createRow(r++);
            for (int i = 0; i < cols.length; i++) {
                Cell hc = h.createCell(i);
                hc.setCellValue(cols[i]);
                hc.setCellStyle(stHead);
            }
            sh.createFreezePane(0, headerRow + 1);

            for (AuditService.RoleTimelineRow row : rows) {
                Row rr = sh.createRow(r++);
                rr.createCell(0).setCellValue(row.username());
                rr.createCell(1).setCellValue(row.userId());
                rr.createCell(2).setCellValue(row.role());
                Cell cd = rr.createCell(3);
                cd.setCellValue(java.sql.Date.valueOf(Instant.ofEpochMilli(row.revTimestamp()).atZone(ZoneId.systemDefault()).toLocalDate()));
                cd.setCellStyle(stDate);
                rr.createCell(4).setCellValue("MA");
            }
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }

    /**
     * CSV: historia ról (Envers) — dodano metadane na górze, timestamp w nazwie, UTF-8.
     */
    @GetMapping(value = "/report/history-roles.csv", produces = "text/csv;charset=UTF-8")
    public void reportHistoryRolesCsv(@RequestParam(required = false) List<String> roles,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                      HttpServletResponse resp) throws Exception {
        final String ts = LocalDateTime.now().format(DTF_TS);
        final String downloadName = "raport-historia-rol-" + ts + ".csv";
        final String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + encoded);
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        long fromMs = from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long toMs = to.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        AuditReader reader = AuditReaderFactory.get(em);

        StringBuilder sb = new StringBuilder();
        // Metadane (2 kolumny): tytuł, użytkownik, data, kryteria
        sb.append("Historia ról (Envers);").append("Użytkownik;")
                .append(escape(Optional.ofNullable(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()).map(a -> a.getName()).orElse("SYSTEM"))).append(EOL);
        sb.append("Data wykonania;").append(LocalDate.now().format(DTF_DATE)).append(EOL);
        sb.append("Kryteria;")
                .append("zakres=").append(from.format(DTF_DATE)).append('–').append(to.format(DTF_DATE))
                .append("; role=")
                .append(roles == null || roles.isEmpty() ? "(brak)" : escape(String.join(",", roles)))
                .append(EOL);


        sb.append("ID;Nazwa użytkownika;Miał rolę (dowolną z filtra) w okresie;Liczba rewizji z rolą;Role zgodne;Pierwsza data;Ostatnia data\n");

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
                    .append(firstTs == null ? "" : LocalDateTime.ofInstant(Instant.ofEpochMilli(firstTs), ZoneId.systemDefault()).toLocalDate().format(DTF_DATE)).append(';')
                    .append(lastTs == null ? "" : LocalDateTime.ofInstant(Instant.ofEpochMilli(lastTs), ZoneId.systemDefault()).toLocalDate().format(DTF_DATE)).append(EOL);
        }
        resp.getWriter().write(sb.toString());
    }

    /**
     * CSV: aktywne konta — metadane (2 kol.), nagłówki, formaty, timestamp w nazwie, UTF-8.
     */
    @GetMapping(value = "/report/active.csv", produces = "text/csv;charset=UTF-8")
    public void reportActiveCsv(@RequestParam(required = false) List<String> roles,
                                @RequestParam(required = false) String rolesCsv,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                HttpServletResponse resp,
                                Principal principal) throws Exception {

        final String generatedBy = (principal != null ? principal.getName() : "SYSTEM");
        final String ts = LocalDateTime.now().format(DTF_TS);
        final String downloadName = "raport-aktywne-konta-" + ts + ".csv";
        final String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");

        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + encoded);
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        List<String> selected = mergeRoles(roles, rolesCsv);
        LocalDateTime fromTs = (from != null ? from.atStartOfDay() : null);
        LocalDateTime toTs = (to != null ? to.atTime(23, 59, 59) : null);

        List<AppUser> users = service.findActiveFiltered(selected, fromTs, toTs);

        StringBuilder sb = new StringBuilder();
        // Metadane (2 kolumny): tytuł, użytkownik, data, kryteria
        sb.append("Raport aktywnych kont;").append("Użytkownik;").append(escape(generatedBy)).append(EOL);
        sb.append("Data wykonania;").append(LocalDate.now().format(DTF_DATE)).append(EOL);
        sb.append("Kryteria;").append(EOL);
        ;
        sb.append("aktywne; prawda").append(EOL);
        ;


        // Nagłówki tabeli
        sb.append("ID;Nazwa użytkownika;Imię;Nazwisko;E-mail;Aktywny;Role;Utworzony\n");

        for (AppUser u : users) {
            String rolesStr = (u.getRoles() == null) ? "" :
                    u.getRoles().stream().map(Role::getName).sorted().collect(Collectors.joining(","));
            String created = formatCreatedDate(u.getCreatedDate());
            sb.append(u.getId()).append(';')
                    .append(escape(u.getUsername())).append(';')
                    .append(escape(u.getFirstName())).append(';')
                    .append(escape(u.getLastName())).append(';')
                    .append(escape(u.getEmail())).append(';')
                    .append(u.isEnabled()).append(';')
                    .append(escape(rolesStr)).append(';')
                    .append(created).append(EOL);
        }
        resp.getWriter().write(sb.toString());
    }

    /**
     * XLSX: aktywne konta — metadane (2 kol.), nagłówki (szare + pogrubione), zamrożenie, format daty yyyy-MM-dd, timestamp w nazwie.
     */
    @GetMapping(value = "/report/active.xlsx")
    public void reportActiveXlsx(@RequestParam(required = false) List<String> roles,
                                 @RequestParam(required = false) String rolesCsv,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 HttpServletResponse resp,
                                 Principal principal) throws Exception {

        final String generatedBy = (principal != null ? principal.getName() : "SYSTEM");
        final String ts = LocalDateTime.now().format(DTF_TS);
        final String downloadName = "raport-aktywne-konta-" + ts + ".xlsx";
        final String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + downloadName + "\"; filename*=UTF-8''" + encoded);
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        List<String> selected = mergeRoles(roles, rolesCsv);
        LocalDateTime fromTs = (from != null ? from.atStartOfDay() : null);
        LocalDateTime toTs = (to != null ? to.atTime(23, 59, 59) : null);
        List<AppUser> users = service.findActiveFiltered(selected, fromTs, toTs);

        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            CreationHelper ch = wb.getCreationHelper();
            Sheet sh = wb.createSheet("AktywneKonta");

            // style
            Font fTitle = wb.createFont();
            fTitle.setBold(true);
            fTitle.setFontHeightInPoints((short) 14);
            CellStyle stTitle = wb.createCellStyle();
            stTitle.setFont(fTitle);
            Font fLbl = wb.createFont();
            fLbl.setBold(true);
            CellStyle stLbl = wb.createCellStyle();
            stLbl.setFont(fLbl);
            CellStyle stVal = wb.createCellStyle();
            short dfDate = ch.createDataFormat().getFormat("yyyy-mm-dd");
            CellStyle stDate = wb.createCellStyle();
            stDate.setDataFormat(dfDate);
            Font fHead = wb.createFont();
            fHead.setBold(true);
            CellStyle stHead = wb.createCellStyle();
            stHead.setFont(fHead);
            stHead.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            stHead.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            stHead.setBorderBottom(BorderStyle.THIN);
            stHead.setBorderTop(BorderStyle.THIN);
            stHead.setBorderLeft(BorderStyle.THIN);
            stHead.setBorderRight(BorderStyle.THIN);

            int r = 0;
            Row r0 = sh.createRow(r++);
            Cell c0 = r0.createCell(0);
            c0.setCellValue("Raport aktywnych kont");
            c0.setCellStyle(stTitle);
            sh.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

            Row r1 = sh.createRow(r++);
            r1.createCell(0).setCellValue("Użytkownik");
            r1.getCell(0).setCellStyle(stLbl);
            r1.createCell(1).setCellValue(generatedBy);
            r1.getCell(1).setCellStyle(stVal);

            Row r2 = sh.createRow(r++);
            r2.createCell(0).setCellValue("Data wykonania");
            r2.getCell(0).setCellStyle(stLbl);
            Cell cDate = r2.createCell(1);
            cDate.setCellValue(java.sql.Date.valueOf(LocalDate.now()));
            cDate.setCellStyle(stDate);

            Row r3 = sh.createRow(r++);
            r3.createCell(0).setCellValue("Kryteria");
            r3.getCell(0).setCellStyle(stLbl);

            Row r4 = sh.createRow(r++);
            r4.createCell(0).setCellValue("aktywne");
            r4.getCell(0).setCellStyle(stVal);
            r4.createCell(1).setCellValue("true");
            r4.getCell(1).setCellStyle(stVal);
            r++;

            String[] cols = {"ID", "Nazwa użytkownika", "Imię", "Nazwisko", "E-mail", "Aktywny", "Role", "Utworzony"};
            int headerRow = r;
            Row h = sh.createRow(r++);
            for (int i = 0; i < cols.length; i++) {
                Cell hc = h.createCell(i);
                hc.setCellValue(cols[i]);
                hc.setCellStyle(stHead);
            }
            sh.createFreezePane(0, headerRow + 1);

            for (AppUser u : users) {
                Row row = sh.createRow(r++);
                row.createCell(0).setCellValue(u.getId());
                row.createCell(1).setCellValue(nullSafe(u.getUsername()));
                row.createCell(2).setCellValue(nullSafe(u.getFirstName()));
                row.createCell(3).setCellValue(nullSafe(u.getLastName()));
                row.createCell(4).setCellValue(nullSafe(u.getEmail()));
                row.createCell(5).setCellValue(u.isEnabled());
                String rolesStr = (u.getRoles() == null) ? "" : u.getRoles().stream().map(Role::getName).sorted().collect(Collectors.joining(","));
                row.createCell(6).setCellValue(rolesStr);
                Cell cCreated = row.createCell(7);
                cCreated.setCellValue(java.sql.Date.valueOf(LocalDate.parse(formatCreatedDate(u.getCreatedDate()))));
                cCreated.setCellStyle(stDate);
            }
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }


    /**
     * Wyświetla szczegóły rewizji użytkownika.
     *
     * @param id          ID użytkownika
     * @param rev         numer rewizji
     * @param changedOnly czy ukryć niezmienione atrybuty/role
     */
    @GetMapping("/{id}/revision/{rev}")
    public String userRevisionDetails(@PathVariable Long id,
                                      @PathVariable Long rev,
                                      @RequestParam(name = "changedOnly", defaultValue = "false") boolean changedOnly,
                                      Model model) {
        AuditService.RevisionDetail det = auditService.getUserRevisionDetail(id, rev);
        AppUser user = appUserRepository.findById(id).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("det", det);
        model.addAttribute("changedOnly", changedOnly);
        return "admin/users/revision";
    }

    /**
     * Eksport szczegółów rewizji do XLSX.
     */
    @GetMapping("/{id}/revision/{rev}/export.xlsx")
    public void exportRevisionXlsx(@PathVariable Long id,
                                   @PathVariable Long rev,
                                   @RequestParam(name = "changedOnly", defaultValue = "false") boolean changedOnly,
                                   HttpServletResponse resp) throws Exception {
        AuditService.RevisionDetail det = auditService.getUserRevisionDetail(id, rev);
        String filename = URLEncoder.encode("szczegoly-rewizji-" + id + "-" + rev + ".xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader(
                "Content-Disposition",
                "attachment; filename=\"" + filename + "\"; filename*=UTF-8''" + filename
        );
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream os = resp.getOutputStream()) {
            var sh = wb.createSheet("Rewizja");
            int r = 0;
            var row0 = sh.createRow(r++);
            row0.createCell(0).setCellValue("Szczegóły rewizji");
            row0.createCell(1).setCellValue(det.revisionId());
            var h = sh.createRow(r++);
            h.createCell(0).setCellValue("Atrybut");
            h.createCell(1).setCellValue("Stara wartość");
            h.createCell(2).setCellValue("Nowa wartość");
            for (var a : det.attributes()) {
                if (changedOnly && !a.changed()) continue;
                var rr = sh.createRow(r++);
                rr.createCell(0).setCellValue(a.name());
                rr.createCell(1).setCellValue(a.oldVal() == null ? "" : a.oldVal());
                rr.createCell(2).setCellValue(a.newVal() == null ? "" : a.newVal());
            }
            java.util.Set<String> oldR = new java.util.TreeSet<>(det.rolesOld());
            java.util.Set<String> newR = new java.util.TreeSet<>(det.rolesNew());
            java.util.Set<String> added = new java.util.TreeSet<>(newR);
            added.removeAll(oldR);
            java.util.Set<String> removed = new java.util.TreeSet<>(oldR);
            removed.removeAll(newR);
            var rOld = sh.createRow(r++);
            rOld.createCell(0).setCellValue("Role (poprzednie)");
            rOld.createCell(1).setCellValue(changedOnly ? String.join(",", removed) : String.join(",", det.rolesOld()));
            var rNew = sh.createRow(r++);
            rNew.createCell(0).setCellValue("Role (bieżące)");
            rNew.createCell(1).setCellValue(changedOnly ? String.join(",", added) : String.join(",", det.rolesNew()));
            for (int i = 0; i < 3; i++) sh.autoSizeColumn(i);
            wb.write(os);
        }
    }
}
