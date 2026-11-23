package com.campusbook.dto.response;

import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import java.time.LocalDateTime;

public record UserResponse(
        String id,
        String email,
        String fullName,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
