
package com.example.privatelogin.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "security.login")
@Getter
@Setter
public class AllowedIpProperties {
    private List<String> allowedCidrs = new ArrayList<>();
}
