package com.kcbbank.platform.security.config;

import com.kcbbank.platform.security.filter.ApiKeyFilter;
import com.kcbbank.platform.security.filter.JwtAuthFilter;
import com.kcbbank.platform.security.properties.SecurityProperties;
import com.kcbbank.platform.security.util.JwtUtil;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for SecurityAutoConfiguration.
 */
class SecurityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SecurityAutoConfiguration.class));

    @Test
    void testAutoConfigurationEnabled_WhenPropertiesProvided() {
        // Given
        String validSecret = Base64.getEncoder().encodeToString(
                Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256).getEncoded()
        );

        // When/Then
        contextRunner
                .withPropertyValues(
                        "bank.security.enabled=true",
                        "bank.security.jwt.enabled=true",
                        "bank.security.jwt.secret=" + validSecret,
                        "bank.security.api-key.enabled=true",
                        "bank.security.api-key.keys.client1=TEST-KEY-001"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(SecurityProperties.class);
                    assertThat(context).hasSingleBean(JwtUtil.class);
                    assertThat(context).hasSingleBean(JwtAuthFilter.class);
                    assertThat(context).hasSingleBean(ApiKeyFilter.class);
                    assertThat(context).hasSingleBean(SecurityFilterChain.class);
                });
    }

    @Test
    void testAutoConfigurationDisabled_WhenSecurityDisabled() {
        // When/Then
        contextRunner
                .withPropertyValues("bank.security.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(SecurityFilterChain.class);
                });
    }

    @Test
    void testJwtDisabled_WhenJwtEnabledIsFalse() {
        // When/Then
        contextRunner
                .withPropertyValues(
                        "bank.security.enabled=true",
                        "bank.security.jwt.enabled=false"
                )
                .run(context -> {
                    assertThat(context).doesNotHaveBean(JwtUtil.class);
                    assertThat(context).doesNotHaveBean(JwtAuthFilter.class);
                });
    }

    @Test
    void testApiKeyDisabled_WhenApiKeyEnabledIsFalse() {
        // Given
        String validSecret = Base64.getEncoder().encodeToString(
                Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256).getEncoded()
        );

        // When/Then
        contextRunner
                .withPropertyValues(
                        "bank.security.enabled=true",
                        "bank.security.jwt.secret=" + validSecret,
                        "bank.security.api-key.enabled=false"
                )
                .run(context -> {
                    assertThat(context).doesNotHaveBean(ApiKeyFilter.class);
                });
    }

    @Test
    void testCorsEnabled_WhenCorsPropertyIsTrue() {
        // Given
        String validSecret = Base64.getEncoder().encodeToString(
                Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256).getEncoded()
        );

        // When/Then
        contextRunner
                .withPropertyValues(
                        "bank.security.enabled=true",
                        "bank.security.jwt.secret=" + validSecret,
                        "bank.security.cors.enabled=true",
                        "bank.security.cors.allowed-origins=http://localhost:3000"
                )
                .run(context -> {
                    assertThat(context).hasBean("corsConfigurationSource");
                });
    }

    @Test
    void testSecurityProperties_LoadedCorrectly() {
        // Given
        String validSecret = Base64.getEncoder().encodeToString(
                Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256).getEncoded()
        );

        // When/Then
        contextRunner
                .withPropertyValues(
                        "bank.security.enabled=true",
                        "bank.security.jwt.enabled=true",
                        "bank.security.jwt.secret=" + validSecret,
                        "bank.security.jwt.expiration-ms=7200000",
                        "bank.security.api-key.enabled=true",
                        "bank.security.api-key.keys.client1=KEY1",
                        "bank.security.api-key.keys.client2=KEY2",
                        "bank.security.public-endpoints[0]=/public/**",
                        "bank.security.public-endpoints[1]=/health"
                )
                .run(context -> {
                    SecurityProperties props = context.getBean(SecurityProperties.class);
                    assertThat(props.isEnabled()).isTrue();
                    assertThat(props.getJwt().isEnabled()).isTrue();
                    assertThat(props.getJwt().getExpirationMs()).isEqualTo(7200000);
                    assertThat(props.getApiKey().getKeys()).hasSize(2);
                    assertThat(props.getApiKey().getKeys()).containsKeys("client1", "client2");
                    assertThat(props.getPublicEndpoints()).contains("/public/**", "/health");
                });
    }
}
