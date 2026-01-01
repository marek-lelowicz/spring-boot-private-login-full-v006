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
public class AppUserUpdateDto {
    @NotBlank(message = "Nazwa użytkownika jest wymagana")
    @Size(max = 256, message = "Nazwa użytkownika może mieć maksymalnie 256 znaków")
    private String username;

    // Hasło opcjonalne — puste oznacza brak zmiany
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

    // nieedytowalne, przesyłane jako hidden, aby zachować wartości
    private Boolean accountNonLocked;
    private Boolean accountNonExpired;
    private Boolean credentialsNonExpired;
    private LocalDate passwordChangedAt;
    private LocalDate lastLoginAt;
    private Integer failedLoginAttempts;
}
