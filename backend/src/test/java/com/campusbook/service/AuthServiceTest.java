package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusbook.dto.request.LoginRequest;
import com.campusbook.dto.request.RegisterRequest;
import com.campusbook.dto.response.AuthResponse;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ForbiddenException;
import com.campusbook.exception.UnauthorizedException;
import com.campusbook.repository.UserRepository;
import com.campusbook.security.JwtService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-16T09:00:00Z"), ZoneId.of("UTC"));

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, FIXED_CLOCK);
    }

    @Test
    void register_success_normalizesEmailAndCreatesUserRole() {
        RegisterRequest request = new RegisterRequest("  User1@Test.COM ", "  Oishi Rahman ", "Secret123!");
        when(userRepository.existsByEmailIgnoreCase("user1@test.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123!")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("user-42");
            return u;
        });

        UserResponse response = authService.register(request);

        assertThat(response.id()).isEqualTo("user-42");
        assertThat(response.email()).isEqualTo("user1@test.com");
        assertThat(response.fullName()).isEqualTo("Oishi Rahman");
        assertThat(response.role()).isEqualTo(Role.USER);
        assertThat(response.enabled()).isTrue();
        assertThat(response.createdAt()).isEqualTo(LocalDateTime.now(FIXED_CLOCK));
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest request = new RegisterRequest("USER1@test.com", "Oishi", "Secret123!");
        when(userRepository.existsByEmailIgnoreCase("user1@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_success_returnsJwtAndUser() {
        User user = new User("user1@test.com", "$2a$10$hash", "Oishi", Role.USER, true, LocalDateTime.now(FIXED_CLOCK));
        user.setId("user-7");
        when(userRepository.findByEmailIgnoreCase("user1@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret123!", "$2a$10$hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt-token-value");
        when(jwtService.getExpirationSeconds()).thenReturn(7200L);

        AuthResponse response = authService.login(new LoginRequest("User1@Test.com", "Secret123!"));

        assertThat(response.accessToken()).isEqualTo("jwt-token-value");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(7200L);
        assertThat(response.user().id()).isEqualTo("user-7");
        assertThat(response.user().email()).isEqualTo("user1@test.com");
        assertThat(response.user().role()).isEqualTo(Role.USER);
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        User user = new User("user1@test.com", "$2a$10$hash", "Oishi", Role.USER, true, LocalDateTime.now(FIXED_CLOCK));
        when(userRepository.findByEmailIgnoreCase("user1@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass!", "$2a$10$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user1@test.com", "WrongPass!")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password")
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void login_unknownEmail_throwsUnauthorized() {
        when(userRepository.findByEmailIgnoreCase("missing@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing@test.com", "Secret123!")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password")
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void login_disabledUser_throwsForbidden() {
        User user = new User("user1@test.com", "$2a$10$hash", "Oishi", Role.USER, false, LocalDateTime.now(FIXED_CLOCK));
        when(userRepository.findByEmailIgnoreCase("user1@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret123!", "$2a$10$hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user1@test.com", "Secret123!")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Account is disabled")
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_DISABLED);
    }
}
