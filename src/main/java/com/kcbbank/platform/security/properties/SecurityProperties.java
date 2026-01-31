package com.kcbbank.platform.security.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration properties for Bank Security Starter.
 * 
 * <p>Allows customization of JWT authentication, API key authentication,
 * and endpoint security rules through application.yaml or application.properties.</p>
 * 
 * <p>Example configuration:</p>
 * <pre>
 * bank:
 *   security:
 *     enabled: true
 *     jwt:
 *       enabled: true
 *       secret: your-base64-encoded-secret
 *       expiration-ms: 3600000
 *     api-key:
 *       enabled: true
 *       header-name: X-API-KEY
 *       keys:
 *         client1: BANK-INT-KEY-001
 *         client2: BANK-INT-KEY-002
 *     public-endpoints:
 *       - /actuator/health/**
 *       - /api/public/**
 * </pre>
 */
@ConfigurationProperties(prefix = "bank.security")
public class SecurityProperties {

    /**
     * Enable or disable the security starter globally.
     */
    private boolean enabled = true;

    /**
     * JWT authentication configuration.
     */
    private Jwt jwt = new Jwt();

    /**
     * API Key authentication configuration.
     */
    private ApiKey apiKey = new ApiKey();

    /**
     * List of endpoint patterns that should be publicly accessible without authentication.
     */
    private List<String> publicEndpoints = new ArrayList<>(List.of(
            "/actuator/health/**",
            "/actuator/health",
            "/actuator/info",
            "/api/token",
            "/api/token/**"
    ));

    /**
     * List of endpoint patterns that require API_CLIENT role.
     */
    private List<String> protectedEndpoints = new ArrayList<>();

    /**
     * Session management configuration.
     */
    private Session session = new Session();

    /**
     * CSRF protection configuration.
     */
    private Csrf csrf = new Csrf();

    /**
     * CORS configuration.
     */
    private Cors cors = new Cors();

    public static class Jwt {
        /**
         * Enable JWT authentication filter.
         */
        private boolean enabled = true;

        /**
         * Base64-encoded secret key for JWT signing.
         * Must be at least 256 bits (32 bytes) when base64-decoded.
         */
        private String secret;

        /**
         * JWT token expiration time in milliseconds.
         * Default: 1 hour (3600000ms)
         */
        private long expirationMs = 3600000L;

        /**
         * Authorization header name.
         * Default: Authorization
         */
        private String headerName = "Authorization";

        /**
         * Token prefix in the Authorization header.
         * Default: Bearer
         */
        private String tokenPrefix = "Bearer ";

        /**
         * Whether to validate token expiration.
         */
        private boolean validateExpiration = true;

        /**
         * Default role to assign to JWT-authenticated users.
         */
        private String defaultRole = "ROLE_API_CLIENT";

        // Getters and Setters
        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMs() {
            return expirationMs;
        }

        public void setExpirationMs(long expirationMs) {
            this.expirationMs = expirationMs;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public String getTokenPrefix() {
            return tokenPrefix;
        }

        public void setTokenPrefix(String tokenPrefix) {
            this.tokenPrefix = tokenPrefix;
        }

        public boolean isValidateExpiration() {
            return validateExpiration;
        }

        public void setValidateExpiration(boolean validateExpiration) {
            this.validateExpiration = validateExpiration;
        }

        public String getDefaultRole() {
            return defaultRole;
        }

        public void setDefaultRole(String defaultRole) {
            this.defaultRole = defaultRole;
        }
    }

    public static class ApiKey {
        /**
         * Enable API Key authentication filter.
         */
        private boolean enabled = true;

        /**
         * HTTP header name to look for API key.
         * Default: X-API-KEY
         */
        private String headerName = "X-API-KEY";

        /**
         * Map of client identifier to API key.
         * Key: client name/identifier
         * Value: the actual API key to validate against
         */
        private Map<String, String> keys = new HashMap<>();

        /**
         * Default role to assign to API key authenticated users.
         */
        private String defaultRole = "ROLE_API_CLIENT";

        // Getters and Setters
        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public Map<String, String> getKeys() {
            return keys;
        }

        public void setKeys(Map<String, String> keys) {
            this.keys = keys;
        }

        public String getDefaultRole() {
            return defaultRole;
        }

        public void setDefaultRole(String defaultRole) {
            this.defaultRole = defaultRole;
        }
    }

    public static class Session {
        /**
         * Session creation policy.
         * Options: ALWAYS, NEVER, IF_REQUIRED, STATELESS
         * Default: STATELESS (for RESTful APIs)
         */
        private String creationPolicy = "STATELESS";

        public String getCreationPolicy() {
            return creationPolicy;
        }

        public void setCreationPolicy(String creationPolicy) {
            this.creationPolicy = creationPolicy;
        }
    }

    public static class Csrf {
        /**
         * Enable CSRF protection.
         * Default: false (typically disabled for stateless REST APIs)
         */
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Cors {
        /**
         * Enable CORS configuration.
         */
        private boolean enabled = false;

        /**
         * Allowed origins for CORS.
         */
        private List<String> allowedOrigins = new ArrayList<>();

        /**
         * Allowed methods for CORS.
         */
        private List<String> allowedMethods = new ArrayList<>(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        /**
         * Allowed headers for CORS.
         */
        private List<String> allowedHeaders = new ArrayList<>(List.of("*"));

        /**
         * Allow credentials for CORS.
         */
        private boolean allowCredentials = true;

        /**
         * Max age for CORS preflight requests.
         */
        private long maxAge = 3600;

        // Getters and Setters
        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }

        public List<String> getAllowedMethods() {
            return allowedMethods;
        }

        public void setAllowedMethods(List<String> allowedMethods) {
            this.allowedMethods = allowedMethods;
        }

        public List<String> getAllowedHeaders() {
            return allowedHeaders;
        }

        public void setAllowedHeaders(List<String> allowedHeaders) {
            this.allowedHeaders = allowedHeaders;
        }

        public boolean isAllowCredentials() {
            return allowCredentials;
        }

        public void setAllowCredentials(boolean allowCredentials) {
            this.allowCredentials = allowCredentials;
        }

        public long getMaxAge() {
            return maxAge;
        }

        public void setMaxAge(long maxAge) {
            this.maxAge = maxAge;
        }
    }

    // Main class getters and setters
    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public ApiKey getApiKey() {
        return apiKey;
    }

    public void setApiKey(ApiKey apiKey) {
        this.apiKey = apiKey;
    }

    public List<String> getPublicEndpoints() {
        return publicEndpoints;
    }

    public void setPublicEndpoints(List<String> publicEndpoints) {
        this.publicEndpoints = publicEndpoints;
    }

    public List<String> getProtectedEndpoints() {
        return protectedEndpoints;
    }

    public void setProtectedEndpoints(List<String> protectedEndpoints) {
        this.protectedEndpoints = protectedEndpoints;
    }

    public Session getSession() {
        return session;
    }

    public void setSession(Session session) {
        this.session = session;
    }

    public Csrf getCsrf() {
        return csrf;
    }

    public void setCsrf(Csrf csrf) {
        this.csrf = csrf;
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }
}
