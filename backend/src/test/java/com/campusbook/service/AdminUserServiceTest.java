package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.campusbook.dto.response.UserResponse;
import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    private AdminUserService adminUserService;

    @BeforeEach
    void setUp() {
        adminUserService = new AdminUserService(userRepository);
    }

    @Test
    void setUserEnabled_self_throwsConflict() {
        assertThatThrownBy(() -> adminUserService.setUserEnabled("admin-1", false, "admin-1"))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CONFLICT);
    }

    @Test
    void setUserEnabled_otherUser_updatesEnabledFlag() {
        User user = new User("u@test.local", "hash", "Student", Role.USER, true, null);
        user.setId("user-1");

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse resp = adminUserService.setUserEnabled("user-1", false, "admin-1");
        assertThat(resp.enabled()).isFalse();
    }
}
