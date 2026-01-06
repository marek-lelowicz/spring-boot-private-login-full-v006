
package com.example.privatelogin.repository;

import com.example.privatelogin.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long>, RevisionRepository<AppUser, Long, Long> , JpaSpecificationExecutor<AppUser> {
    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsernameAndIdNot(String username, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<AppUser> findByEnabledTrue();

    List<AppUser> findAllByOrderByUsernameAsc();

    @Query(value = """
            select count(u.id) from users u 
                        join user_roles ur on u.id= ur.user_id  
                        join roles r on r.id = ur.role_id
                        where r.id = :roleId
            """, nativeQuery = true)
    long countUsersByRoleId(@Param("roleId") Long roleId);

    // alternatywnie boolean:
    @Query(value = """
            select (count(u.id) > 0) from users u
            join user_roles ur on u.id= ur.user_id  
            join roles r on r.id = ur.role_id
            where r.id = :roleId
            """, nativeQuery = true)
    boolean existsByRoleId(@Param("roleId") Long roleId);

    List<AppUser> findAllByIdInOrderByUsernameAsc(List<Long> users);


    @Query("""
        select u from AppUser u
        where u.enabled = true
          and u.accountNonLocked = true
          and u.lastLoginAt is not null
          and u.lastLoginAt <= :cutoff
    """)
    List<AppUser> findCandidatesForLock(@Param("cutoff") LocalDate cutoff);

}
