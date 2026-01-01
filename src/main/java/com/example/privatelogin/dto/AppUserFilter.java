package com.example.privatelogin.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppUserFilter {
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private Boolean enabled;
}
