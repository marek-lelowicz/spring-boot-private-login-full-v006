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
import com.example.privatelogin.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.Set;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/users")
public class AppUserController {
    private final AppUserService service;
    private final AppUserMapper mapper;
    private final PasswordService passwordService;
    private final RoleRepository roleRepository;

    @GetMapping
    public String list(
            @ModelAttribute("filter") AppUserFilter filter,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "username") String sort,
            @RequestParam(defaultValue = "asc") String dir,
            Model model
    ) {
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
        // walidacja unikalności
        if (!br.hasFieldErrors("username") && service.existsUsername(form.getUsername())) {
            br.rejectValue("username", "unique", "Nazwa użytkownika jest już zajęta");
        }
        if (!br.hasFieldErrors("email") && service.existsEmail(form.getEmail())) {
            br.rejectValue("email", "unique", "Adres e-mail jest już używany");
        }
        if (br.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
            return "admin/users/form";
        }
        AppUser entity = mapper.toEntity(form);
        Set<Long> ids = form.getRoleIds();
        if (ids != null && !ids.isEmpty()) {
            entity.setRoles(new HashSet<>(roleRepository.findAllById(ids)));
        }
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
        // uzupełnij roleIds do DTO
        Set<Long> currentRoleIds = new HashSet<>();
        if (entity.getRoles() != null) {
            for (Role r : entity.getRoles()) { currentRoleIds.add(r.getId()); }
        }
        dto.setRoleIds(currentRoleIds);

        model.addAttribute("form", dto);
        model.addAttribute("isEdit", true);
        model.addAttribute("id", id);
        model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
        return "admin/users/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("form") @Valid AppUserUpdateDto form, BindingResult br, Model model) {
        // walidacja unikalności (z pominięciem bieżącego rekordu)
        if (!br.hasFieldErrors("username") && service.existsUsernameOther(form.getUsername(), id)) {
            br.rejectValue("username", "unique", "Nazwa użytkownika jest już zajęta");
        }
        if (!br.hasFieldErrors("email") && service.existsEmailOther(form.getEmail(), id)) {
            br.rejectValue("email", "unique", "Adres e-mail jest już używany");
        }
        if (br.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("id", id);
            model.addAttribute("allRoles", roleRepository.findAll(Sort.by("name")));
            return "admin/users/form";
        }
        AppUser entity = service.findById(id);
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            form.setPassword(null);
        }
        mapper.updateEntityFromDto(form, entity);
        // aktualizacja ról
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

    // Backendowe generowanie hasła
    @GetMapping(value = "/password/generate", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String generatePassword(@RequestParam(defaultValue = "16") int length) {
        return passwordService.generate(length);
    }
}
