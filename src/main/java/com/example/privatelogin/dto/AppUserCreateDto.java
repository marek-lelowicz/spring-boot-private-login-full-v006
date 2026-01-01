package com.example.privatelogin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.time.LocalDate;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppUserCreateDto {
    @NotBlank(message = "Nazwa użytkownika jest wymagana")
    @Size(max = 256, message = "Nazwa użytkownika może mieć maksymalnie 256 znaków")
    private String username;

    @NotBlank(message = "Hasło jest wymagane")
    private String password;

    @NotBlank(message = "Imię jest wymagane")
    private String firstName;

    @NotBlank(message = "Nazwisko jest wymagane")
    private String lastName;

    @NotBlank(message = "E-mail jest wymagany")
    @Email(message = "Niepoprawny format e-mail")
    @Size(max = 256, message = "E-mail może mieć maksymalnie 256 znaków")
    private String email;

    private Boolean enabled = true;

    // role selection (IDs)
    private Set<Long> roleIds;

    // nieedytowalne, przesyłane jako hidden (domyślne wartości)
    private Boolean accountNonLocked = true;
    private Boolean accountNonExpired = true;
    private Boolean credentialsNonExpired = true;
    private LocalDate passwordChangedAt;
    private LocalDate lastLoginAt;
    private Integer failedLoginAttempts = 0;
}
