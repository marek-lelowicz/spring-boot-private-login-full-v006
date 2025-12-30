
package com.example.privatelogin.web.admin.roles;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@NoArgsConstructor
@AllArgsConstructor
@Data
public class RoleForm {
    @NotBlank
    @Size(min = 3, max = 128)
    private String name;

    @NotBlank
    @Size(min = 3, max = 256)
    private String displayName;

    @Size(max = 2048)
    private String description;

    private boolean active = true;
}
