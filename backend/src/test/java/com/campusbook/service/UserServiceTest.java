package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusbook.dto.request.ChangePasswordRequest;
import com.campusbook.dto.request.UpdateProfileRequest;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void updateProfile_trimsAndSavesFullName() {
        User user = new User("user1@test.com", "$2a$10$hash", "Old Name", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = userService.updateProfile("user-1", new UpdateProfileRequest("  New Name  "));

        assertThat(updated.fullName()).isEqualTo("New Name");
    }

    @Test
    void changePassword_wrongCurrentPassword_throwsBusinessRuleException() {
        User user = new User("user1@test.com", "$2a$10$hash", "User", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "$2a$10$hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword("user-1", new ChangePasswordRequest("wrongPass", "NewSecret123!")))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CURRENT_PASSWORD);
    }

    @Test
    void changePassword_validCurrentPassword_updatesHash() {
        User user = new User("user1@test.com", "$2a$10$oldHash", "User", Role.USER, true, LocalDateTime.of(2026, 11, 16, 10, 0));
        user.setId("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldSecret123!", "$2a$10$oldHash")).thenReturn(true);
        when(passwordEncoder.encode("NewSecret123!")).thenReturn("$2a$10$newHash");

        userService.changePassword("user-1", new ChangePasswordRequest("OldSecret123!", "NewSecret123!"));

        assertThat(user.getPasswordHash()).isEqualTo("$2a$10$newHash");
        verify(userRepository).save(user);
    }
}
