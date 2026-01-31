package com.kcbbank.platform.security.filter;

import com.kcbbank.platform.security.properties.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ApiKeyFilter.
 */
class ApiKeyFilterTest {

    private ApiKeyFilter apiKeyFilter;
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
        securityProperties.getApiKey().setKeys(Map.of(
                "client1", "TEST-KEY-001",
                "client2", "TEST-KEY-002"
        ));
        securityProperties.setPublicEndpoints(List.of("/api/token", "/actuator/**"));

        apiKeyFilter = new ApiKeyFilter(securityProperties);

        // Setup mocks
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);
    }

    @Test
    void testDoFilterInternal_ValidApiKey() throws Exception {
        // Given
        when(request.getHeader("X-API-KEY")).thenReturn("TEST-KEY-001");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getRequestURI()).thenReturn("/api/customers");

        // When
        apiKeyFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("client1", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(anyInt(), anyString());
    }

    @Test
    void testDoFilterInternal_InvalidApiKey() throws Exception {
        // Given
        when(request.getHeader("X-API-KEY")).thenReturn("INVALID-KEY");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getRequestURI()).thenReturn("/api/customers");

        // When
        apiKeyFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(response).sendError(eq(HttpServletResponse.SC_UNAUTHORIZED), eq("Invalid API Key"));
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void testDoFilterInternal_NoApiKeyHeader() throws Exception {
        // Given
        when(request.getHeader("X-API-KEY")).thenReturn(null);

        // When
        apiKeyFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(anyInt(), anyString());
    }

    @Test
    void testDoFilterInternal_MultipleValidKeys() throws Exception {
        // Given - Test with second key
        when(request.getHeader("X-API-KEY")).thenReturn("TEST-KEY-002");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getRequestURI()).thenReturn("/api/customers");

        // When
        apiKeyFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("client2", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void testShouldNotFilter_PublicEndpoint() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/api/token");
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        boolean shouldNotFilter = apiKeyFilter.shouldNotFilter(request);

        // Then
        assertTrue(shouldNotFilter);
    }

    @Test
    void testShouldNotFilter_JwtBearerPresent() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/api/customers");
        when(request.getHeader("Authorization")).thenReturn("Bearer some-jwt-token");

        // When
        boolean shouldNotFilter = apiKeyFilter.shouldNotFilter(request);

        // Then
        assertTrue(shouldNotFilter);
    }

    @Test
    void testShouldNotFilter_ProtectedEndpointNoJwt() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/api/customers");
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        boolean shouldNotFilter = apiKeyFilter.shouldNotFilter(request);

        // Then
        assertFalse(shouldNotFilter);
    }

    @Test
    void testShouldNotFilter_ActuatorEndpoint() throws Exception {
        // Given
        when(request.getServletPath()).thenReturn("/actuator/health");
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        boolean shouldNotFilter = apiKeyFilter.shouldNotFilter(request);

        // Then
        assertTrue(shouldNotFilter);
    }

    @Test
    void testDoFilterInternal_CustomHeaderName() throws Exception {
        // Given - Change header name
        securityProperties.getApiKey().setHeaderName("X-Custom-API-Key");
        apiKeyFilter = new ApiKeyFilter(securityProperties);

        when(request.getHeader("X-Custom-API-Key")).thenReturn("TEST-KEY-001");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getRequestURI()).thenReturn("/api/customers");

        // When
        apiKeyFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }
}
