package com.example.privatelogin.web.admin;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.dto.AppUserCreateDto;
import com.example.privatelogin.dto.AppUserFilter;
import com.example.privatelogin.dto.AppUserUpdateDto;
import com.example.privatelogin.dto.PageWindow;
import com.example.privatelogin.mapper.AppUserMapper;
import com.example.privatelogin.repository.RoleRepository;
import com.example.privatelogin.service.AppUserService;
import com.example.privatelogin.service.AuditService;
import com.example.privatelogin.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Controller @RequiredArgsConstructor
@RequestMapping("/admin/users")
public class AppUserController {
    private final AppUserService service;
    private final AppUserMapper mapper;
    private final PasswordService passwordService;
    private final RoleRepository roleRepository;
    private final AuditService auditService;

    @GetMapping
    public String list(@ModelAttribute("filter") AppUserFilter filter,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "username") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        page = Math.max(page, 1); size = Math.max(Math.min(size, 100), 1);
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(direction, sort));
        Page<AppUser> users = service.findAll(filter, pageable);
        PageWindow window = PageWindow.of(page, users.getTotalPages(), 7);
        model.addAttribute("page", users);
        model.addAttribute("size", size);
        model.addAttribute("sortField", sort);
        model.addAttribute("dir", direction.isAscending()?"asc":"desc");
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
        if (!br.hasFieldErrors("username") && service.existsUsername(form.getUsername())) br.rejectValue("username","unique","Nazwa użytkownika jest już zajęta");
        if (!br.hasFieldErrors("email") && service.existsEmail(form.getEmail())) br.rejectValue("email","unique","Adres e-mail jest już używany");
        if (br.hasErrors()) { model.addAttribute("isEdit", false); model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name"))); return "admin/users/form"; }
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
        if (!br.hasFieldErrors("username") && service.existsUsernameOther(form.getUsername(), id)) br.rejectValue("username","unique","Nazwa użytkownika jest już zajęta");
        if (!br.hasFieldErrors("email") && service.existsEmailOther(form.getEmail(), id)) br.rejectValue("email","unique","Adres e-mail jest już używany");
        if (br.hasErrors()) { model.addAttribute("isEdit", true); model.addAttribute("id", id); model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name"))); return "admin/users/form"; }
        AppUser entity = service.findById(id);
        if (form.getPassword()==null || form.getPassword().isBlank()) form.setPassword(null);
        mapper.updateEntityFromDto(form, entity);
        Set<Long> ids = form.getRoleIds(); if (ids == null) ids = Set.of();
        entity.setRoles(new HashSet<>(roleRepository.findAllById(ids)));
        service.save(entity);
        return "redirect:/admin/users/{id}";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) { service.delete(id); return "redirect:/admin/users"; }

    @GetMapping("/history")
    public String historyAll(@ModelAttribute("filter") AppUserFilter filter,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(defaultValue = "revTimestamp") String sort,
                             @RequestParam(defaultValue = "desc") String dir,
                             Model model) {
        page = Math.max(page, 1); size = Math.max(Math.min(size,100),1);
        Pageable pageable = PageRequest.of(page-1,size);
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

    @GetMapping("/{id}/history")
    public String historyUser(@PathVariable Long id,
                              @RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
        page = Math.max(page,1); size = Math.max(Math.min(size,100),1);
        Pageable pageable = PageRequest.of(page-1,size);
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

    @GetMapping(value = "/password/generate", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String generatePassword(@RequestParam(defaultValue = "16") int length) { return passwordService.generate(length); }
}
