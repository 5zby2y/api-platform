package com.zby.api.common.utils;

import com.zby.api.common.dto.JwtClaims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    @Test
    void testGenerateAndVerifyJwt() {
        String secret = "test-jwt-secret-key";
        String token = JwtUtils.generateToken(10L, "zby", "ADMIN", secret, 3600);

        JwtClaims claims = JwtUtils.verifyAndParse(token, secret);
        assertNotNull(claims);
        assertEquals(Long.valueOf(10L), claims.getUserId());
        assertEquals("zby", claims.getUsername());
        assertEquals("ADMIN", claims.getRole());

        assertNull(JwtUtils.verifyAndParse(token, "wrong-secret"));
        assertNull(JwtUtils.verifyAndParse(token + "x", secret));
    }

    @Test
    void testExpiredJwtReturnsNull() {
        String token = JwtUtils.generateToken(10L, "zby", "USER", "secret", -10);
        assertNull(JwtUtils.verifyAndParse(token, "secret"));
    }
}
