package com.kcbbank.platform.security.filter;

import com.kcbbank.platform.security.properties.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Filter for API Key authentication.
 * 
 * <p>Validates API keys provided in HTTP headers (default: X-API-KEY)
 * against configured keys in {@code bank.security.api-key.keys}.</p>
 * 
 * <p>This filter automatically skips public endpoints and requests
 * that already have JWT Bearer tokens.</p>
 */
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyFilter.class);
    
    private final SecurityProperties securityProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public ApiKeyFilter(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) 
            throws ServletException, IOException {
        
        String headerName = securityProperties.getApiKey().getHeaderName();
        String apiKey = request.getHeader(headerName);
        
        if (apiKey == null) {
            filterChain.doFilter(request, response);
            return;
        }
        
        Map<String, String> validKeys = securityProperties.getApiKey().getKeys();
        String clientId = getClientIdForApiKey(apiKey, validKeys);
        
        if (clientId == null) {
            log.warn("Invalid API Key from IP {} (path: {})", request.getRemoteAddr(), request.getRequestURI());
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid API Key");
            return;
        }
        
        // Mark request as authenticated
        String defaultRole = securityProperties.getApiKey().getDefaultRole();
        log.debug("API Key Authenticated for client: {} from IP {} (path: {})",
                clientId, request.getRemoteAddr(), request.getRequestURI());
        
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        clientId,
                        null,
                        List.of(new SimpleGrantedAuthority(defaultRole))
                );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    /**
     * Find the client ID for a given API key.
     */
    private String getClientIdForApiKey(String apiKey, Map<String, String> validKeys) {
        for (Map.Entry<String, String> entry : validKeys.entrySet()) {
            if (entry.getValue().equals(apiKey)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        String auth = request.getHeader("Authorization");
        
        // Skip if JWT Bearer token is present
        String tokenPrefix = securityProperties.getJwt().getTokenPrefix();
        if (auth != null && auth.startsWith(tokenPrefix)) {
            return true;
        }
        
        // Check if path matches any public endpoint pattern
        for (String publicEndpoint : securityProperties.getPublicEndpoints()) {
            if (pathMatcher.match(publicEndpoint, path)) {
                return true;
            }
        }
        
        return false;
    }
}
