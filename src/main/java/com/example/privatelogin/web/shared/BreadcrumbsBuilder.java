
package com.example.privatelogin.web.shared;

import lombok.ToString;

@ToString
public final class BreadcrumbsBuilder {
    private BreadcrumbsBuilder() {}

    // Główne sekcje
    public static Breadcrumbs home() {
        return new Breadcrumbs().add("Strona główna", "/", "bi bi-house");
    }
    public static Breadcrumbs secure() {
        return home().add("Obszar chroniony", "/secure", "bi bi-shield-check");
    }
    public static Breadcrumbs admin() {
        return home().add("Administracja", "/admin", "bi bi-gear");
    }
    public static Breadcrumbs account() {
        return home().add("Konto", "/account", "bi bi-person-circle");
    }

    // Role (Administracja)
    public static Breadcrumbs adminRolesList() {
        return admin().add("Role", "/admin/roles", "bi bi-shield-lock");
    }
    public static Breadcrumbs adminRolesCreate() {
        return adminRolesList().add("Nowa rola", null, "bi bi-plus-lg");
    }
    public static Breadcrumbs adminRolesEdit(Long id) {
        return adminRolesList().add("Edycja", null, "bi bi-pencil");
    }

    // Konto / hasło
    public static Breadcrumbs accountPassword() {
        return account().add("Hasło", "/account/password", "bi bi-key");
    }
}
