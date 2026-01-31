package com.kcbbank.platform.security.filter;

import com.kcbbank.platform.security.properties.SecurityProperties;
import com.kcbbank.platform.security.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filter for JWT Bearer token authentication.
 * 
 * <p>Extracts JWT token from the Authorization header, validates it,
 * and sets up Spring Security authentication context if valid.</p>
 * 
 * <p>This filter automatically skips public endpoints defined in
 * {@code bank.security.public-endpoints}.</p>
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    
    private final JwtUtil jwtUtil;
    private final SecurityProperties securityProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public JwtAuthFilter(JwtUtil jwtUtil, SecurityProperties securityProperties) {
        this.jwtUtil = jwtUtil;
        this.securityProperties = securityProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) 
            throws IOException, ServletException {
        
        String headerName = securityProperties.getJwt().getHeaderName();
        String tokenPrefix = securityProperties.getJwt().getTokenPrefix();
        String authHeader = request.getHeader(headerName);
        
        if (authHeader != null && authHeader.startsWith(tokenPrefix)) {
            String token = authHeader.substring(tokenPrefix.length());
            try {
                jwtUtil.validateToken(token);
                String subject = jwtUtil.getSubject(token);
                String defaultRole = securityProperties.getJwt().getDefaultRole();
                
                List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(defaultRole));
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(subject, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
                
                log.debug("JWT Authenticated for user: {} from IP {} (path: {})",
                        subject, request.getRemoteAddr(), request.getRequestURI());
            } catch (Exception ex) {
                log.warn("JWT Authentication failed (from IP {}): {}", request.getRemoteAddr(), ex.getMessage());
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired JWT token");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        
        // Check if path matches any public endpoint pattern
        for (String publicEndpoint : securityProperties.getPublicEndpoints()) {
            if (pathMatcher.match(publicEndpoint, path)) {
                return true;
            }
        }
        
        return false;
    }
}

