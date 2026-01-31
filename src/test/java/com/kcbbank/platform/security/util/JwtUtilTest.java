package com.kcbbank.platform.security.util;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Key;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JwtUtil.
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private String validSecret;

    @BeforeEach
    void setUp() {
        // Generate a valid 256-bit key
        Key key = Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256);
        validSecret = Base64.getEncoder().encodeToString(key.getEncoded());
        jwtUtil = new JwtUtil(validSecret);
    }

    @Test
    void testGenerateToken() {
        // Given
        String subject = "test-user";
        long expirationMillis = 3600000; // 1 hour

        // When
        String token = jwtUtil.generateToken(subject, expirationMillis);

        // Then
        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertTrue(token.split("\\.").length == 3); // JWT has 3 parts
    }

    @Test
    void testValidateToken_ValidToken() {
        // Given
        String subject = "test-user";
        String token = jwtUtil.generateToken(subject, 3600000);

        // When/Then
        assertDoesNotThrow(() -> jwtUtil.validateToken(token));
    }

    @Test
    void testValidateToken_InvalidToken() {
        // Given
        String invalidToken = "invalid.jwt.token";

        // When/Then
        assertThrows(JwtException.class, () -> jwtUtil.validateToken(invalidToken));
    }

    @Test
    void testValidateToken_ExpiredToken() {
        // Given
        String subject = "test-user";
        String token = jwtUtil.generateToken(subject, -1000); // Already expired

        // When/Then
        assertThrows(JwtException.class, () -> jwtUtil.validateToken(token));
    }

    @Test
    void testGetSubject() {
        // Given
        String subject = "test-user";
        String token = jwtUtil.generateToken(subject, 3600000);

        // When
        String extractedSubject = jwtUtil.getSubject(token);

        // Then
        assertEquals(subject, extractedSubject);
    }

    @Test
    void testValidateToken_TamperedToken() {
        // Given
        String subject = "test-user";
        String token = jwtUtil.generateToken(subject, 3600000);
        String tamperedToken = token.substring(0, token.length() - 5) + "XXXXX";

        // When/Then
        assertThrows(JwtException.class, () -> jwtUtil.validateToken(tamperedToken));
    }

    @Test
    void testConstructor_InvalidSecret() {
        // Given
        String invalidSecret = "too-short";

        // When/Then
        assertThrows(Exception.class, () -> new JwtUtil(invalidSecret));
    }
}
