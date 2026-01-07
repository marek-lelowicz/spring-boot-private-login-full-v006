package com.example.privatelogin.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Log4j2(topic = "com.example.privatelogin.audit")
public class UserOperationLoggingInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String user = (auth != null ? auth.getName() : "anonymous");
        Map<String, String> params = new LinkedHashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String n = names.nextElement();
            params.put(n, request.getParameter(n));
        }
        log.info("user='{}' method={} path={} params={} remote={}", user, request.getMethod(), request.getRequestURI(), params, request.getRemoteAddr());
        return true;
    }
}
