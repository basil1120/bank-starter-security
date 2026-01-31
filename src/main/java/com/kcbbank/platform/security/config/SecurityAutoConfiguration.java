package com.kcbbank.platform.security.config;

import com.kcbbank.platform.security.filter.ApiKeyFilter;
import com.kcbbank.platform.security.filter.JwtAuthFilter;
import com.kcbbank.platform.security.properties.SecurityProperties;
import com.kcbbank.platform.security.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Auto-configuration for Bank Security Starter.
 * 
 * <p>This configuration is automatically activated when the starter is included
 * in the classpath and can be disabled with {@code bank.security.enabled=false}.</p>
 * 
 * <p>Features included:</p>
 * <ul>
 *   <li>JWT Bearer token authentication</li>
 *   <li>API Key authentication via HTTP headers</li>
 *   <li>Flexible endpoint security rules</li>
 *   <li>CORS configuration</li>
 *   <li>Actuator endpoint protection</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnWebApplication
@ConditionalOnProperty(prefix = "bank.security", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(SecurityProperties.class)
@EnableWebSecurity
@Import({ActuatorConfig.class})
public class SecurityAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(SecurityAutoConfiguration.class);

    private final SecurityProperties securityProperties;

    public SecurityAutoConfiguration(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
        log.info("Bank Security Starter is enabled");
        log.info("JWT Authentication: {}", securityProperties.getJwt().isEnabled() ? "Enabled" : "Disabled");
        log.info("API Key Authentication: {}", securityProperties.getApiKey().isEnabled() ? "Enabled" : "Disabled");
        log.info("Public Endpoints: {}", securityProperties.getPublicEndpoints());
    }

    /**
     * Creates JwtUtil bean for JWT operations if JWT is enabled.
     */
    @Bean
    @ConditionalOnProperty(prefix = "bank.security.jwt", name = "enabled", havingValue = "true", matchIfMissing = true)
    public JwtUtil jwtUtil() {
        String secret = securityProperties.getJwt().getSecret();
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException(
                    "JWT secret is required when JWT authentication is enabled. " +
                    "Please set bank.security.jwt.secret in your configuration."
            );
        }
        log.info("JwtUtil bean created with expiration: {}ms", securityProperties.getJwt().getExpirationMs());
        return new JwtUtil(secret);
    }

    /**
     * Creates JwtAuthFilter bean if JWT authentication is enabled.
     */
    @Bean
    @ConditionalOnProperty(prefix = "bank.security.jwt", name = "enabled", havingValue = "true", matchIfMissing = true)
    public JwtAuthFilter jwtAuthFilter(JwtUtil jwtUtil) {
        log.info("JwtAuthFilter bean created");
        return new JwtAuthFilter(jwtUtil, securityProperties);
    }

    /**
     * Creates ApiKeyFilter bean if API Key authentication is enabled.
     */
    @Bean
    @ConditionalOnProperty(prefix = "bank.security.api-key", name = "enabled", havingValue = "true", matchIfMissing = true)
    public ApiKeyFilter apiKeyFilter() {
        if (securityProperties.getApiKey().getKeys().isEmpty()) {
            log.warn("API Key authentication is enabled but no keys are configured. " +
                    "Set bank.security.api-key.keys in your configuration.");
        } else {
            log.info("ApiKeyFilter bean created with {} configured keys", 
                    securityProperties.getApiKey().getKeys().size());
        }
        return new ApiKeyFilter(securityProperties);
    }

    /**
     * Configures CORS if enabled.
     */
    @Bean
    @ConditionalOnProperty(prefix = "bank.security.cors", name = "enabled", havingValue = "true")
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(securityProperties.getCors().getAllowedOrigins());
        configuration.setAllowedMethods(securityProperties.getCors().getAllowedMethods());
        configuration.setAllowedHeaders(securityProperties.getCors().getAllowedHeaders());
        configuration.setAllowCredentials(securityProperties.getCors().isAllowCredentials());
        configuration.setMaxAge(securityProperties.getCors().getMaxAge());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        log.info("CORS configured with origins: {}", securityProperties.getCors().getAllowedOrigins());
        return source;
    }

    /**
     * Configures the security filter chain with JWT and API Key filters.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.info("Configuring SecurityFilterChain");

        // CSRF configuration
        if (securityProperties.getCsrf().isEnabled()) {
            http.csrf(csrf -> csrf.ignoringRequestMatchers(
                    securityProperties.getPublicEndpoints().toArray(new String[0])
            ));
            log.info("CSRF protection enabled");
        } else {
            http.csrf(csrf -> csrf.disable());
            log.info("CSRF protection disabled");
        }

        // CORS configuration
        if (securityProperties.getCors().isEnabled()) {
            http.cors(cors -> cors.configurationSource(corsConfigurationSource()));
        }

        // Session management
        SessionCreationPolicy sessionPolicy = SessionCreationPolicy.valueOf(
                securityProperties.getSession().getCreationPolicy()
        );
        http.sessionManagement(session -> session.sessionCreationPolicy(sessionPolicy));
        log.info("Session creation policy: {}", sessionPolicy);

        // Authorization rules
        http.authorizeHttpRequests(auth -> {
            // Public endpoints
            for (String endpoint : securityProperties.getPublicEndpoints()) {
                auth.requestMatchers(endpoint).permitAll();
            }

            // Protected endpoints requiring specific roles
            if (!securityProperties.getProtectedEndpoints().isEmpty()) {
                for (String endpoint : securityProperties.getProtectedEndpoints()) {
                    auth.requestMatchers(endpoint).hasRole("API_CLIENT");
                }
            }

            // All other requests require authentication
            auth.anyRequest().authenticated();
        });

        // Add filters conditionally
        if (securityProperties.getApiKey().isEnabled()) {
            http.addFilterBefore(apiKeyFilter(), UsernamePasswordAuthenticationFilter.class);
            log.info("ApiKeyFilter added to filter chain");
        }

        if (securityProperties.getJwt().isEnabled()) {
            http.addFilterBefore(jwtAuthFilter(jwtUtil()), UsernamePasswordAuthenticationFilter.class);
            log.info("JwtAuthFilter added to filter chain");
        }

        log.info("SecurityFilterChain configured successfully");
        return http.build();
    }
}
