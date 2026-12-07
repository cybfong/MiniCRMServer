package com.oji.mini_crm_server.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtServiceTest {

    @Test
    void generateAndValidateAccessToken_shouldWork() {
        JwtService svc = new JwtService();
        String token = svc.generateAccessToken("alice");
        String extracted = svc.extractUserName(token);
        assertThat(extracted).isEqualTo("alice");

        UserDetails ud = User.withUsername("alice").password("x").roles("USER").build();
        boolean valid = svc.validateToken(token, ud);
        assertThat(valid).isTrue();
        assertThat(svc.isRefreshTokenValid(token)).isFalse();
    }

    @Test
    void generateAndValidateRefreshToken_shouldWork() {
        JwtService svc = new JwtService();
        String refreshToken = svc.generateRefreshToken("alice");

        assertThat(svc.isTokenValid(refreshToken)).isTrue();
        assertThat(svc.isRefreshTokenValid(refreshToken)).isTrue();
        assertThat(svc.extractUserName(refreshToken)).isEqualTo("alice");
    }

    @Test
    void isTokenValid_malformedOrNullToken_shouldReturnFalse() {
        JwtService svc = new JwtService();
        assertThat(svc.isTokenValid("invalid.jwt.token")).isFalse();
        assertThat(svc.isRefreshTokenValid("invalid.jwt.token")).isFalse();
        assertThat(svc.isRefreshTokenValid(null)).isFalse();
    }
}