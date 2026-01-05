package com.example.privatelogin.dto;

import lombok.*;

/** Wpis zmiany roli: dodanie/odebranie dla użytkownika w konkretnej rewizji. */
@Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
public class RoleChangeEntry {
    private Long revisionId;
    private String date;         // yyyy-MM-dd
    private String operator;     // z AuditRevision.username (jeśli dostępny)
    private String operation;    // DODANO/USUNIĘTO
    private String roleName;
    private String username;
    private Long userId;
}
