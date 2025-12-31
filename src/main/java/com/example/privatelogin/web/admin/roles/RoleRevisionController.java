
package com.example.privatelogin.web.admin.roles;


import com.example.privatelogin.service.RoleGlobalRevisionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/roles/revisions")
public class RoleRevisionController {

    private final RoleGlobalRevisionService svc;

    public RoleRevisionController(RoleGlobalRevisionService svc) {
        this.svc = svc;
    }

    @GetMapping
    public String allRevisions(@RequestParam(required = false) String username,
                               @RequestParam(required = false) String sessionId,
                               @RequestParam(required = false) String ip,
                               @RequestParam(required = false) String operation,
                               @RequestParam(required = false) String rtype,
                               @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime from,
                               @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime to,
                               @RequestParam(required = false) String name,
                               @RequestParam(required = false) String displayName,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) Boolean active,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               @RequestParam(defaultValue = "timestamp") String sort,
                               @RequestParam(defaultValue = "desc") String dir,
                               Model model) {

        RoleGlobalRevisionService.GlobalFilters f = new RoleGlobalRevisionService.GlobalFilters();
        f.username = username;
        f.sessionId = sessionId;
        f.ipAddress = ip;
        f.operationType = operation;
        f.revisionType = rtype;
        f.from = from;
        f.to = to;
        f.name = name;
        f.displayName = displayName;
        f.description = description;
        f.active = active;

        RoleGlobalRevisionService.PageResult pageResult = svc.findAllRevisions(f, page, size, sort, dir);

        model.addAttribute("filters", f);
        model.addAttribute("data", pageResult);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("page", page);
        model.addAttribute("size", size);

        // totalPages do paginacji
        long totalPages = (long) Math.ceil(pageResult.total() * 1.0 / pageResult.size());
        model.addAttribute("totalPages", totalPages);

        return "/admin/roles/revisions";
    }

    @GetMapping(value = "/export.csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String username,
                                            @RequestParam(required = false) String sessionId,
                                            @RequestParam(required = false) String ip,
                                            @RequestParam(required = false) String operation,
                                            @RequestParam(required = false) String rtype,
                                            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime from,
                                            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime to,
                                            @RequestParam(required = false) String name,
                                            @RequestParam(required = false) String displayName,
                                            @RequestParam(required = false) String description,
                                            @RequestParam(required = false) Boolean active,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "1000") int size,
                                            @RequestParam(defaultValue = "timestamp") String sort,
                                            @RequestParam(defaultValue = "desc") String dir) {

        RoleGlobalRevisionService.GlobalFilters f = new RoleGlobalRevisionService.GlobalFilters();
        f.username = username;
        f.sessionId = sessionId;
        f.ipAddress = ip;
        f.operationType = operation;
        f.revisionType = rtype;
        f.from = from;
        f.to = to;
        f.name = name;
        f.displayName = displayName;
        f.description = description;
        f.active = active;

        RoleGlobalRevisionService.PageResult pageResult = svc.findAllRevisions(f, page, size, sort, dir);
        String csv = svc.toCsv(pageResult, f);
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=role_revisions.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bytes);
    }
}
