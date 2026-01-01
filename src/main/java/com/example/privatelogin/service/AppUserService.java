package com.example.privatelogin.service;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.dto.AppUserFilter;
import com.example.privatelogin.repository.AppUserRepository;
import com.example.privatelogin.service.query.AppUserSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AppUserService {
    private final AppUserRepository repository;

    public Page<AppUser> findAll(AppUserFilter filter, Pageable pageable) {
        return repository.findAll(AppUserSpecifications.withFilter(filter), pageable);
    }

    public AppUser findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Nie znaleziono użytkownika ID=" + id));
    }

    public AppUser save(AppUser user) { return repository.save(user); }
    public void delete(Long id) { repository.deleteById(id); }

    public boolean existsUsername(String username) { return repository.existsByUsername(username); }
    public boolean existsEmail(String email) { return repository.existsByEmail(email); }
    public boolean existsUsernameOther(String username, Long id) { return repository.existsByUsernameAndIdNot(username, id); }
    public boolean existsEmailOther(String email, Long id) { return repository.existsByEmailAndIdNot(email, id); }
}
