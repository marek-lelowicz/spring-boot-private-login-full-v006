
package com.example.privatelogin.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.envers.Audited;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Audited // <— włącza Envers
public class AppUser  extends BaseEntity implements UserDetails {


    @Column(unique = true, nullable = false,  length = 256)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Email
    @Column(unique = true, nullable = false, length = 256)
    private String email;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "account_non_locked", nullable = false)
    private boolean accountNonLocked = true;

    @Column(name = "password_changed_at")
    private LocalDate passwordChangedAt;

    @Column(name = "last_login")
    private LocalDate lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    private boolean accountNonExpired = true;
    private boolean credentialsNonExpired = true;

    // zazwyczaj wyłączamy audyt kolekcji ról, ale możesz to usunąć jeśli chcesz śledzić zmiany przypisań
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id"))
    @Audited
    private Set<Role> roles = new HashSet<>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(r -> new SimpleGrantedAuthority(r.getName()))
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isAccountNonExpired() { return accountNonExpired; }

    @Override
    public boolean isAccountNonLocked() { return accountNonLocked; }

    @Override
    public boolean isCredentialsNonExpired() { return credentialsNonExpired; }

    @Override
    public boolean isEnabled() { return enabled; }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        AppUser appUser = (AppUser) o;
        return getId() != null && Objects.equals(getId(), appUser.getId());
    }

    /**
     * Sprawdza, czy użytkownik posiada wskazaną rolę.
     * @param roleName nazwa roli, np. ROLE_ADMIN
     * @return true, jeśli posiada
     */
    public boolean hasRole(String roleName) {
        return roles != null && roles.stream().anyMatch(r -> roleName.equals(r.getName()));
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" +
                "id = " + getId() + ", " +
                "username = " + getUsername() + ", " +
                "password = " + getPassword() + ", " +
                "firstName = " + getFirstName() + ", " +
                "lastName = " + getLastName() + ", " +
                "email = " + getEmail() + ", " +
                "enabled = " + isEnabled() + ", " +
                "accountNonLocked = " + isAccountNonLocked() + ", " +
                "passwordChangedAt = " + getPasswordChangedAt() + ", " +
                "lastLoginAt = " + getLastLoginAt() + ", " +
                "failedLoginAttempts = " + getFailedLoginAttempts() + ", " +
                "accountNonExpired = " + isAccountNonExpired() + ", " +
                "credentialsNonExpired = " + isCredentialsNonExpired() + ", " +
                "createdBy = " + getCreatedBy() + ", " +
                "createdDate = " + getCreatedDate() + ", " +
                "lastModifiedBy = " + getLastModifiedBy() + ", " +
                "lastModifiedDate = " + getLastModifiedDate() + ")";
    }
}
