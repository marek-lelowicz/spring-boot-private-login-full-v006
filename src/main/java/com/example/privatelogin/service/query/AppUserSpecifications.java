package com.example.privatelogin.service.query;

import com.example.privatelogin.domain.AppUser;

import com.example.privatelogin.dto.AppUserFilter;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;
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
}
