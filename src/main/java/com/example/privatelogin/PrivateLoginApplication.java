
package com.example.privatelogin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PrivateLoginApplication {
    public static void main(String[] args) {
        SpringApplication.run(PrivateLoginApplication.class, args);
    }
 }
