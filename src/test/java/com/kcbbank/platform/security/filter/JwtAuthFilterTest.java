package com.kcbbank.platform.security.filter;

import com.kcbbank.platform.security.properties.SecurityProperties;
import com.kcbbank.platform.security.util.JwtUtil;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for JwtAuthFilter.
 */
class JwtAuthFilterTest {

    private JwtAuthFilter jwtAuthFilter;
    private JwtUtil jwtUtil;
    private SecurityProperties securityProperties;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        // Clear security context before each test
        SecurityContextHolder.clearContext();

        // Setup properties
        securityProperties = new SecurityProperties();
        String validSecret = Base64.getEncoder().encodeToString(
                Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256).getEncoded()
        );
        securityProperties.getJwt().setSecret(validSecret);
        securityProperties.setPublicEndpoints(List.of("/api/token", "/actuator/**"));

        jwtUtil = new JwtUtil(validSecret);
        jwtAuthFilter = new JwtAuthFilter(jwtUtil, securityProperties);

        // Setup mocks
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);
    }

    @Test
    void testDoFilterInternal_ValidToken() throws Exception {
        // Given
        String token = jwtUtil.generateToken("test-user", 3600000);
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getRequestURI()).thenReturn("/api/customers");

        // When
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("test-user", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(anyInt(), anyString());
    }

    @Test
    void testDoFilterInternal_InvalidToken() throws Exception {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer invalid-token");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(response).sendError(eq(HttpServletResponse.SC_UNAUTHORIZED), anyString());
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void testDoFilterInternal_NoAuthorizationHeader() throws Exception {
        // Given
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(anyInt(), anyString());
    }

    @Test
    void testDoFilterInternal_ExpiredToken() throws Exception {
        // Given
        String expiredToken = jwtUtil.generateToken("test-user", -1000);
        when(request.getHeader("Authorization")).thenReturn("Bearer " + expiredToken);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(response).sendError(eq(HttpServletResponse.SC_UNAUTHORIZED), anyString());
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void testShouldNotFilter_PublicEndpoint() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/api/token");

        // When
        boolean shouldNotFilter = jwtAuthFilter.shouldNotFilter(request);

        // Then
        assertTrue(shouldNotFilter);
    }

    @Test
    void testShouldNotFilter_ActuatorEndpoint() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/actuator/health");

        // When
        boolean shouldNotFilter = jwtAuthFilter.shouldNotFilter(request);

        // Then
        assertTrue(shouldNotFilter);
    }

    @Test
    void testShouldNotFilter_ProtectedEndpoint() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/api/customers");

        // When
        boolean shouldNotFilter = jwtAuthFilter.shouldNotFilter(request);

        // Then
        assertFalse(shouldNotFilter);
    }

    @Test
    void testDoFilterInternal_NonBearerToken() throws Exception {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Basic dXNlcjpwYXNz");

        // When
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(anyInt(), anyString());
    }
}
