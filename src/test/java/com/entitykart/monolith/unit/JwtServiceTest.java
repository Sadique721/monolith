package com.entitykart.monolith.unit;

import com.entitykart.monolith.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private final String secret = "abcdefghijklmnopqrstuvwxyz1234567890_super_secret_test_key_32bytes";
    private final long expiration = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret", secret);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", expiration);
    }

    @Test
    @DisplayName("Unit Test: Generate and validate token successfully")
    void testGenerateAndValidateToken() {
        String token = jwtService.generateToken(101L, "customer@example.com", "CUSTOMER");
        assertNotNull(token);
        assertTrue(token.length() > 20);

        assertTrue(jwtService.validateToken(token));
        assertEquals("customer@example.com", jwtService.extractUsername(token));
        assertEquals(101L, jwtService.extractUserId(token));
        assertEquals("CUSTOMER", jwtService.extractRole(token));
    }

    @Test
    @DisplayName("Unit Test: Reject tampered token")
    void testTamperedTokenFails() {
        String token = jwtService.generateToken(102L, "user@example.com", "ADMIN");
        String tampered = token.substring(0, token.length() - 5) + "abcde";
        assertFalse(jwtService.validateToken(tampered));
    }

    @Test
    @DisplayName("Unit Test: Reject empty or malformed token")
    void testMalformedToken() {
        assertFalse(jwtService.validateToken("not.a.valid.jwt"));
        assertFalse(jwtService.validateToken(""));
        assertFalse(jwtService.validateToken(null));
    }
}
