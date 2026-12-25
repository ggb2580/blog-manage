package com.blog.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("test-secret-key-that-is-at-least-256-bits-long-1234567890", 3600000);
    }

    @Test
    void shouldGenerateAndValidateToken() {
        String token = jwtUtil.generateToken(1L, "admin");
        assertNotNull(token);
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void shouldExtractUserIdFromToken() {
        String token = jwtUtil.generateToken(42L, "testuser");
        Long userId = jwtUtil.getUserId(token);
        assertEquals(42L, userId);
    }

    @Test
    void tokenVersionChangesWhenPasswordChanges() {
        String v1 = JwtUtil.tokenVersion("$2a$10$oldHashValue");
        String v2 = JwtUtil.tokenVersion("$2a$10$newHashValue");
        assertNotEquals(v1, v2);
        assertEquals(12, v1.length());

        String token = jwtUtil.generateToken(1L, "admin", v1);
        assertEquals(v1, jwtUtil.getTokenVersion(token));
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void shouldRejectInvalidToken() {
        assertFalse(jwtUtil.validateToken("invalid-token"));
        assertFalse(jwtUtil.validateToken(""));
        assertFalse(jwtUtil.validateToken(null));
    }
}
