
package com.example.privatelogin.web.admin.roles;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RoleForm {
    @NotBlank
    @Size(min = 3, max = 128)
    private String name; // np. ROLE_ADM

    @NotBlank
    @Size(min = 3, max = 256)
    private String displayName;

    @Size(max = 2048)
    private String description;
}
