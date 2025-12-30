
package com.example.privatelogin.service;

import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.repository.RoleRepository;
import com.example.privatelogin.web.NotFoundException;
import com.example.privatelogin.web.ReferentialIntegrityException;
import com.example.privatelogin.web.admin.roles.RoleForm;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final AppUserRepository userRepository;

    public Page<Role> findPage(int page, int size, String sort, String dir, String q, String activeParam) {
        String sortProp = (sort == null || sort.isBlank()) ? "name" : sort;
        Sort s = Sort.by(sortProp);
        s = (dir != null && dir.equalsIgnoreCase("desc")) ? s.descending() : s.ascending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), s);
        Boolean active = null;
        if (activeParam != null && !activeParam.isBlank() && !"all".equalsIgnoreCase(activeParam)) {
            active = Boolean.valueOf(activeParam);
        }
        boolean hasQ = (q != null && !q.isBlank());
        if (hasQ && active != null) {
            return roleRepository.findByNameContainingIgnoreCaseAndActive(q.trim(), active, pageable);
        } else if (hasQ) {
            return roleRepository.findByNameContainingIgnoreCase(q.trim(), pageable);
        } else if (active != null) {
            return roleRepository.findByActive(active, pageable);
        }
        return roleRepository.findAll(pageable);
    }

    public RoleForm toForm(Role r) {
        RoleForm f = new RoleForm();
        f.setName(r.getName());
        f.setDisplayName(r.getDisplayName());
        f.setDescription(r.getDescription());
        f.setActive(r.isActive());
        return f;
    }

    public Role fromForm(RoleForm f) {
        return Role.builder()
                .name(f.getName())
                .displayName(f.getDisplayName())
                .description(f.getDescription())
                .active(f.isActive())
                .build();
    }

    public Role create(RoleForm f) {
        assertUnique(f.getName(), null);
        Role r = fromForm(f);
        return roleRepository.save(r);
    }

    public Role update(Long id, RoleForm f) {
        Role r = roleRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Rola nie istnieje"));
        if (!r.getName().equals(f.getName())) {
            assertUnique(f.getName(), id);
        }
        r.setName(f.getName());
        r.setDisplayName(f.getDisplayName());
        r.setDescription(f.getDescription());
        r.setActive(f.isActive());
        return roleRepository.save(r);
    }

    public Role findById(Long id) {
        return roleRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Rola nie istnieje"));
    }

    public void delete(Long id) {
        roleRepository.deleteById(id);
    }

    private void assertUnique(String name, Long excludeId) {
        if (name == null) return;
        boolean exists = roleRepository.existsByName(name);
        if (!exists) return;
        if (excludeId == null) throw new IllegalArgumentException("Rola o podanej nazwie już istnieje");
        Role existing = roleRepository.findByName(name).orElse(null);
        if (existing != null && !existing.getId().equals(excludeId)) {
            throw new IllegalArgumentException("Rola o podanej nazwie już istnieje");
        }
    }

    @Transactional
    public void deleteRole(Long roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Rola nie istnieje (id=" + roleId + ")"));

        long count = userRepository.countUsersByRoleId(roleId);
        if (count > 0) {
            // rzucamy kontrolowany wyjątek z informacją pod modal
            throw new ReferentialIntegrityException(
                    "Nie można usunąć roli, ponieważ jest przypisana do " + count + " użytkowników."
            );
        }

        roleRepository.delete(role);
    }
}

