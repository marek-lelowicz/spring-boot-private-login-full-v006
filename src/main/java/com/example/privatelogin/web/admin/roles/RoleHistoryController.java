package com.example.privatelogin.web.admin.roles;

;
import com.example.privatelogin.service.RoleAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/admin/roles/history")
@RequiredArgsConstructor
public class RoleHistoryController {
    private final RoleAuditService audit;


    @GetMapping
    public String view(@RequestParam(required = false) String user,
                       @RequestParam(required = false) String role,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size,
                       Model model) {

        Pageable pageable = PageRequest.of(page, size);

        // Pobierz słowniki (do walidacji i dropdownów na froncie)
        var usernames = audit.allUsernames();
        var roles = audit.allRoleNames();
        var users = audit.allAppUser();
        // Normalizacja wejścia (trim, pusty -> null)
        String selUser = (user == null || user.trim().isEmpty()) ? null : user.trim();
        String selRole = (role == null || role.trim().isEmpty()) ? null : role.trim();

        // Walidacja
        String errorMsg = null;
        if (selUser != null && !usernames.contains(selUser)) {
            errorMsg = "Wybrany użytkownik nie istnieje.";
        }
        if (errorMsg == null && selRole != null && !roles.contains(selRole)) {
            errorMsg = "Wybrana rola nie istnieje.";
        }

        // Jeśli błąd -> NIE pobieraj danych (blokada raportów)
        if (errorMsg != null) {
            model.addAttribute("error", errorMsg);
            // Pusta strona wyników (nie wołamy audit.findRoleChanges(...))
            model.addAttribute("page", org.springframework.data.domain.Page.empty(pageable));
        } else {
            // OK -> pobierz wyniki
            var result = audit.findRoleChanges(selUser, selRole, pageable);
            model.addAttribute("page", result);
        }

        // Atrybuty do widoku (dropdowny + bieżące wybory)
        //model.addAttribute("usernames", usernames);
        model.addAttribute("users", users);
        model.addAttribute("roles", roles);
        model.addAttribute("selUser", selUser == null ? "" : selUser);
        model.addAttribute("selRole", selRole == null ? "" : selRole);

        return "/admin/role/history";
    }


    @GetMapping(value = "/export.csv")
    public void exportCsv(@RequestParam(required=false) String user,
                          @RequestParam(required=false) String role,
                          @RequestParam(defaultValue="0") int page,
                          @RequestParam(defaultValue="2000") int size,
                          Principal principal,
                          HttpServletResponse resp) throws Exception {
        var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-ss"));
        String filename = URLEncoder.encode("zmiany-rol-"+ts+".csv", StandardCharsets.UTF_8).replace("+","%20");
        resp.setHeader("Content-Disposition", "attachment; filename=\""+filename+"\"; filename*=UTF-8''"+filename);
        resp.setContentType("text/csv; charset=UTF-8");
        var result = audit.findRoleChanges(user, role, PageRequest.of(page, size));
        Map<String,String> crit = new LinkedHashMap<>();
        crit.put("Użytkownik", user==null?"(wszyscy)":user);
        crit.put("Rola", role==null?"(wszystkie)":role);
        audit.exportCsv(result, "Zmiany przypisań ról", principal!=null?principal.getName():"SYSTEM", crit, resp.getOutputStream());
    }

    @GetMapping(value = "/export.xlsx")
    public void exportXlsx(@RequestParam(required=false) String user,
                           @RequestParam(required=false) String role,
                           @RequestParam(defaultValue="0") int page,
                           @RequestParam(defaultValue="2000") int size,
                           Principal principal,
                           HttpServletResponse resp) throws Exception {
        var ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-ss"));
        String filename = URLEncoder.encode("zmiany-rol-"+ts+".xlsx", StandardCharsets.UTF_8).replace("+","%20");
        resp.setHeader("Content-Disposition", "attachment; filename=\""+filename+"\"; filename*=UTF-8''"+filename);
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        var result = audit.findRoleChanges(user, role, PageRequest.of(page, size));
        Map<String,String> crit = new LinkedHashMap<>();
        crit.put("Użytkownik", user==null?"(wszyscy)":user);
        crit.put("Rola", role==null?"(wszystkie)":role);
        audit.exportXlsx(result, "Zmiany przypisań ról", principal!=null?principal.getName():"SYSTEM", crit, resp.getOutputStream());
    }
}
