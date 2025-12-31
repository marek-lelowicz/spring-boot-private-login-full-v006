
package com.example.privatelogin.web.admin.roles;

import com.example.privatelogin.domain.Role;
import com.example.privatelogin.service.RoleDiffService;
import com.example.privatelogin.service.RoleHistoryService;
import com.example.privatelogin.service.RoleService;
import com.example.privatelogin.web.NotFoundException;
import com.example.privatelogin.web.ReferentialIntegrityException;
import com.example.privatelogin.web.shared.BreadcrumbsBuilder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
public class RolesAdminController {

    private final RoleService roleService;
    private final RoleHistoryService roleHistoryService;
    private final RoleDiffService roleDiffService;

    @GetMapping(value = {"", "/list"})
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir,
                       @RequestParam(required = false, name = "q") String q,
                       @RequestParam(required = false, name = "active") String active,
                       Model model) {
        Page<Role> pageObj = roleService.findPage(page, size, sort, dir, q, active);
        model.addAttribute("pageTitle", "Administracja / Role / Lista");
        model.addAttribute("rolesPage", pageObj);
        model.addAttribute("pageNumber", pageObj.getNumber());
        model.addAttribute("pageSize", pageObj.getSize());
        model.addAttribute("totalPages", pageObj.getTotalPages());
        model.addAttribute("isFirst", pageObj.isFirst());
        model.addAttribute("isLast", pageObj.isLast());
        model.addAttribute("pageContent", pageObj.getContent());

        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("q", q);
        model.addAttribute("active", (active == null || active.isBlank()) ? "all" : active);
        model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesList());
        System.out.println(BreadcrumbsBuilder.adminRolesList());
        return "admin/roles/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
        model.addAttribute("form", new RoleForm());
        model.addAttribute("mode", "create");
        model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesCreate());
        return "admin/roles/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") RoleForm form,
                         BindingResult binding,
                         Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
            model.addAttribute("mode", "create");
            model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesCreate());
            return "admin/roles/form";
        }
        try {
            roleService.create(form);
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("name", "unique", ex.getMessage());
            model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
            model.addAttribute("mode", "create");
            model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesCreate());
            return "admin/roles/form";
        }
        return "redirect:/admin/roles";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Role r = roleService.findById(id);
        model.addAttribute("pageTitle", "Administracja / Role / Edycja");
        model.addAttribute("form", roleService.toForm(r));
        model.addAttribute("roleId", id);
        model.addAttribute("mode", "edit");
        model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesEdit(id));
        return "admin/roles/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") RoleForm form,
                         BindingResult binding,
                         Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("pageTitle", "Administracja / Role / Edycja");
            model.addAttribute("mode", "edit");
            model.addAttribute("roleId", id);
            model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesEdit(id));
            return "admin/roles/form";
        }
        try {
            roleService.update(id, form);
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("name", "unique", ex.getMessage());
            model.addAttribute("pageTitle", "Administracja / Role / Edycja");
            model.addAttribute("mode", "edit");
            model.addAttribute("roleId", id);
            model.addAttribute("breadcrumbs", BreadcrumbsBuilder.adminRolesEdit(id));
            return "admin/roles/form";
        }
        return "redirect:/admin/roles";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            roleService.deleteRole(id);
            ra.addFlashAttribute("toastSuccess", "Rola została usunięta.");
        } catch (ReferentialIntegrityException e) {
            ra.addFlashAttribute("modalTitle", "Usunięcie roli zablokowane");
            ra.addFlashAttribute("modalMessage", e.getMessage());
            ra.addFlashAttribute("modalVariant", "warning");
        } catch (NotFoundException e) {
            ra.addFlashAttribute("toastWarning", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("modalTitle", "Usunięcie roli zablokowane");
            ra.addFlashAttribute("modalMessage", "Nie można usunąć roli, ponieważ istnieją powiązani użytkownicy.");
            ra.addFlashAttribute("modalVariant", "warning");
        }
        return "redirect:/admin/roles";
    }

    @GetMapping("/{id}/history")
    public String history(@PathVariable Long id,
                          @RequestParam(required = false) String username,
                          @RequestParam(required = false) String operation,
                          @RequestParam(required = false) String ip,
                          @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime from,
                          @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime to,
                          Model model) {
        var filter = new RoleHistoryService.RoleHistoryFilter(username, operation, ip, from, to);
        var revisions = roleHistoryService.getRevisions(id, filter);
        List<Long> revisionNumbers = roleHistoryService.getRevisionNumbers(id);
        model.addAttribute("revisions", revisions);
        model.addAttribute("revisionNumbers", revisionNumbers);
        model.addAttribute("role", roleService.findById(id));
        model.addAttribute("filter", filter);
        return "admin/roles/history";
    }

    @GetMapping("/{id}/history/diff")
    public String diff(@PathVariable Long id,
                       @RequestParam Long revA,
                       @RequestParam Long revB,
                       Model model) {
        var diff = roleDiffService.diff(id, revA, revB);
        model.addAttribute("role", roleService.findById(id));
        model.addAttribute("revA", revA);
        model.addAttribute("revB", revB);
        model.addAttribute("diff", diff);
        return "admin/roles/diff";
    }

    @GetMapping("/{id}/history/diff/changed")
    public String diffChanged(@PathVariable Long id,
                              @RequestParam Long revA,
                              @RequestParam Long revB,
                              Model model) {
        var changes = roleDiffService.changedOnly(id, revA, revB);
        model.addAttribute("role", roleService.findById(id));
        model.addAttribute("revA", revA);
        model.addAttribute("revB", revB);
        model.addAttribute("changes", changes);
        return "/admin/roles/diff-changed";
    }

}
