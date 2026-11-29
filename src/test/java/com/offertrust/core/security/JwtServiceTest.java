package com.offertrust.core.security;

import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret",
                "b2ZmZXJ0cnVzdC1zdXBlci1zZWNyZXQta2V5LWZvci1qd3QtdG9rZW4tc2lnbmluZy0yMDI2LWhhY2thdGhvbg==");
        ReflectionTestUtils.setField(jwtService, "accessTokenExpirationMs", 3600000L);
        ReflectionTestUtils.setField(jwtService, "refreshTokenExpirationMs", 86400000L);

        User user = User.builder()
                .id(42L)
                .fullName("Priya Sharma")
                .email("priya@acmetech.com")
                .passwordHash("encoded")
                .role(Role.HR)
                .active(true)
                .blacklisted(false)
                .build();
        principal = new UserPrincipal(user);
    }

    @Test
    void generateAndValidateAccessToken() {
        String token = jwtService.generateAccessToken(principal);
        assertNotNull(token);
        assertEquals("priya@acmetech.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, principal));
        assertFalse(jwtService.isRefreshToken(token));
    }

    @Test
    void generateAndValidateRefreshToken() {
        String refreshToken = jwtService.generateRefreshToken(principal);
        assertNotNull(refreshToken);
        assertTrue(jwtService.isRefreshToken(refreshToken));
        assertTrue(jwtService.isTokenValid(refreshToken, principal));
    }
}
