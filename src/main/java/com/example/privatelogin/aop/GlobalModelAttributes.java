
// src/main/java/com/example/shared/web/GlobalModelAttributes.java
package com.example.privatelogin.aop;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.Year;


@ControllerAdvice
public class GlobalModelAttributes {

    @Value("${app.name:Moduł administracyjny}")
    private String appName;

    @Value("${app.version:dev}")
    private String appVersion;

    @ModelAttribute("appName")
    public String appName() { return appName; }

    @ModelAttribute("appVersion")
    public String appVersion() { return appVersion; }

    @ModelAttribute("currentYear")
    public int currentYear() { return Year.now().getValue(); }
}
