package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.campusbook.config.AppProperties;
import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.security.JwtService;
import io.jsonwebtoken.Claims;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private AppProperties properties;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.getJwt().setSecret("0123456789abcdef0123456789abcdef0123456789abcdef");
        properties.getJwt().setExpirationMinutes(120);
    }

    @Test
    void generateAndParseToken_validWithinExpiry() {
        Clock issueClock = Clock.fixed(Instant.parse("2026-11-16T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(properties, issueClock);

        User user = new User("user1@test.com", "hash", "Oishi", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-5");

        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        Claims claims = jwtService.parseClaims(token);
        assertThat(claims.getSubject()).isEqualTo("user1@test.com");
        assertThat(claims.get("uid", String.class)).isEqualTo("user-5");
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
    }

    @Test
    void expiredToken_isRejected() {
        Clock issueClock = Clock.fixed(Instant.parse("2026-11-16T10:00:00Z"), ZoneOffset.UTC);
        Clock afterExpiryClock = Clock.fixed(Instant.parse("2026-11-16T12:01:00Z"), ZoneOffset.UTC);

        JwtService issuer = new JwtService(properties, issueClock);
        JwtService verifier = new JwtService(properties, afterExpiryClock);

        User user = new User("user1@test.com", "hash", "Oishi", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-5");

        String token = issuer.generateToken(user);

        assertThat(verifier.isTokenValid(token)).isFalse();
    }

    @Test
    void tamperedPayload_isRejected() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-16T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(properties, clock);

        User user = new User("user1@test.com", "hash", "Oishi", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-5");

        String token = jwtService.generateToken(user);
        String[] parts = token.split("\\.");
        String decodedPayload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String escalatedPayload = decodedPayload.replace("\"USER\"", "\"ADMIN\"");
        String tamperedToken = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(escalatedPayload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        assertThat(jwtService.isTokenValid(tamperedToken)).isFalse();
    }
}
