package com.example.privatelogin.service;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.domain.Role;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Serwis administracyjny: lista uzytkownikow, zmiana roli.
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AdminUserService {
    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;

    public Page<AppUser> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public AppUser getUserOrThrow(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Uzytkownik nie istnieje: " + id));
    }

    @Transactional
    public void updateUserRoles(Long targetUserId, List<String> roleNames, Authentication auth) {
        AppUser target = getUserOrThrow(targetUserId);
        String actor = auth.getName();
        boolean actorIsPrivAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_PRIVILEGE_ADMIN".equals(a.getAuthority()));
        boolean isSelf = target.getUsername().equals(actor);
        if (actorIsPrivAdmin && isSelf) {
            throw new AccessDeniedException("Uzytkownik z rola PRIVILAGE_ADMIN nie moze zmieniac wlasnych roli.");
        }
        List<Role> roles = (roleNames == null ? List.of() : roleRepository.findByNameIn(roleNames));
        target.setRoles(new HashSet<>(roles));
        log.info("[AUDIT] {} -> zmienil role uzytkownika '{}' (id={}) na {}", actor, target.getUsername(), target.getId(), roleNames);
    }

    public List<Role> listActiveRoles() {
        return roleRepository.findByActiveTrue();
    }
}
