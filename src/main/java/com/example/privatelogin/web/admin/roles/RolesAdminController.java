
package com.example.privatelogin.web.admin.roles;

import com.example.privatelogin.domain.Role;
import com.example.privatelogin.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
public class RolesAdminController {

    private final RoleService roleService;

    @GetMapping({"/list",""})
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir,
                       @RequestParam(required = false, name = "q") String q,
                       Model model) {
        Page<Role> pageObj = roleService.findPage(page, size, sort, dir, q);
        model.addAttribute("pageTitle", "Administracja / Role / Lista");
        model.addAttribute("rolesPage", pageObj); // wciąż przekazujemy Page dla kompatybilności
        // Dodatkowo prymitywy, aby widok nie zależał od typu (Page vs Pageable):
        model.addAttribute("pageNumber", pageObj.getNumber());
        model.addAttribute("pageSize", pageObj.getSize());
        model.addAttribute("totalPages", pageObj.getTotalPages());
        model.addAttribute("isFirst", pageObj.isFirst());
        model.addAttribute("isLast", pageObj.isLast());
        model.addAttribute("pageContent", pageObj.getContent());

        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("q", q);
        // Breadcrumbs
        model.addAttribute("bc1", "Administracja");
        model.addAttribute("bc2", "Role");
        model.addAttribute("bc3", "Lista");
        return "admin/roles/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
        model.addAttribute("form", new RoleForm());
        model.addAttribute("mode", "create");
        model.addAttribute("bc1", "Administracja");
        model.addAttribute("bc2", "Role");
        model.addAttribute("bc3", "Nowa rola");
        return "admin/roles/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") RoleForm form,
                         BindingResult binding,
                         Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
            model.addAttribute("mode", "create");
            model.addAttribute("bc1", "Administracja");
            model.addAttribute("bc2", "Role");
            model.addAttribute("bc3", "Nowa rola");
            return "admin/roles/form";
        }
        try {
            roleService.create(form);
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("name", "unique", ex.getMessage());
            model.addAttribute("pageTitle", "Administracja / Role / Nowa rola");
            model.addAttribute("mode", "create");
            model.addAttribute("bc1", "Administracja");
            model.addAttribute("bc2", "Role");
            model.addAttribute("bc3", "Nowa rola");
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
        model.addAttribute("bc1", "Administracja");
        model.addAttribute("bc2", "Role");
        model.addAttribute("bc3", "Edycja");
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
            model.addAttribute("bc1", "Administracja");
            model.addAttribute("bc2", "Role");
            model.addAttribute("bc3", "Edycja");
            return "admin/roles/form";
        }
        try {
            roleService.update(id, form);
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("name", "unique", ex.getMessage());
            model.addAttribute("pageTitle", "Administracja / Role / Edycja");
            model.addAttribute("mode", "edit");
            model.addAttribute("roleId", id);
            model.addAttribute("bc1", "Administracja");
            model.addAttribute("bc2", "Role");
            model.addAttribute("bc3", "Edycja");
            return "admin/roles/form";
        }
        return "redirect:/admin/roles";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        // Prosty delete; w produkcji warto sprawdzić referencje (czy rola przypisana do użytkowników)
        // i w razie potrzeby zablokować lub odpiąć przed usunięciem.
        try {
            roleService.delete(id);
        } catch (IllegalArgumentException ex) {
            // ignorujemy
        }
        return "redirect:/admin/roles";
    }
}
