
package com.example.privatelogin.repository;

import com.example.privatelogin.domain.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.history.RevisionRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long>, RevisionRepository<Role, Long, Long> {
    Optional<Role> findByName(String name);

    boolean existsByName(String name);

    Page<Role> findByNameContainingIgnoreCase(String name, Pageable pageable);

    Page<Role> findByActive(boolean active, Pageable pageable);

    Page<Role> findByNameContainingIgnoreCaseAndActive(String name, boolean active, Pageable pageable);

    List<Role> findByNameIn(List<String> names);

    List<Role> findByActiveTrue();
}
