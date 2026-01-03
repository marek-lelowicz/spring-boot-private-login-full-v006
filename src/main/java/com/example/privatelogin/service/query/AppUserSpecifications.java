package com.example.privatelogin.service.query;

import com.example.privatelogin.domain.AppUser;

import com.example.privatelogin.dto.AppUserFilter;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AppUserSpecifications {
    private AppUserSpecifications() {}

    public static Specification<AppUser> withFilter(AppUserFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (f != null) {
                if (StringUtils.hasText(f.getUsername())) {
                    predicates.add(cb.like(cb.lower(root.get("username")), "%" + f.getUsername().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(f.getFirstName())) {
                    predicates.add(cb.like(cb.lower(root.get("firstName")), "%" + f.getFirstName().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(f.getLastName())) {
                    predicates.add(cb.like(cb.lower(root.get("lastName")), "%" + f.getLastName().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(f.getEmail())) {
                    predicates.add(cb.like(cb.lower(root.get("email")), "%" + f.getEmail().toLowerCase() + "%"));
                }
                if (f.getEnabled() != null) {
                    predicates.add(cb.equal(root.get("enabled"), f.getEnabled()));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<AppUser> activeFiltered(List<String> roleNames,
                                                        LocalDateTime createdFrom,
                                                        LocalDateTime createdTo) {
        return (root, query, cb) -> {
            query.distinct(true);

            var p = cb.conjunction();

            // tylko aktywni
            p = cb.and(p, cb.isTrue(root.get("enabled")));

            // zakres dat
            if (createdFrom != null) {
                p = cb.and(p, cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            }
            if (createdTo != null) {
                p = cb.and(p, cb.lessThanOrEqualTo(root.get("createdAt"), createdTo));
            }

            // filtr po roli (lista ról)
            if (roleNames != null && !roleNames.isEmpty()) {
                var rolesJoin = root.join("roles", JoinType.LEFT);
                p = cb.and(p, rolesJoin.get("name").in(roleNames));
            }

            return p;
        };
    }
}
