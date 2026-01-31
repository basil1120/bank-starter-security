package com.kcbbank.platform.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyFilter.class);

    private static final Set<String> VALID_KEYS = Set.of("BANK-INT-KEY-001");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String apiKey = request.getHeader("X-API-KEY");
        if (apiKey == null) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!VALID_KEYS.contains(apiKey)) {
            log.warn("❌ Invalid API Key from IP {} (path: {})", request.getRemoteAddr(), request.getRequestURI());
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid API Key");
            return;
        }
        // ✅ MARK REQUEST AS AUTHENTICATED
        log.info("✅ API Key Authenticated for user: {} from IP {} (path: {})",
                "api-key-client", request.getRemoteAddr(), request.getRequestURI());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "api-key-client",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_API_CLIENT"))
                );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }


    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        String auth = request.getHeader("Authorization");
        return (auth != null && auth.startsWith("Bearer "))   // Skip for JWT/bearer
                || path.equals("/api/token")
                || path.startsWith("/actuator");
    }
}
