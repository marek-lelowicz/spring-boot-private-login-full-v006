
package com.example.privatelogin.audit.evners;


import com.example.privatelogin.audit.evners.util.IpHolder;
import com.example.privatelogin.audit.evners.util.SessionIdHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RequestContextCaptureFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String sessionId = (request.getSession(false) != null) ? request.getSession(false).getId() : null;
            SessionIdHolder.set(sessionId);

            String ip = extractClientIp(request);
            IpHolder.set(ip);

            filterChain.doFilter(request, response);
        } finally {
            SessionIdHolder.clear();
            IpHolder.clear();
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String xri = request.getHeader("X-Real-IP");
        if (xri != null && !xri.isBlank()) {
            return xri.trim();
        }
        return request.getRemoteAddr();
    }
}
