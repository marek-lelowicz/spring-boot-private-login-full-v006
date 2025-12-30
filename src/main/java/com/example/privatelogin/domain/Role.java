
package com.example.privatelogin.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name; // e.g. ROLE_ADM, ROLE_HOST, ...

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "description", length = 2048)
    private String description;
}
