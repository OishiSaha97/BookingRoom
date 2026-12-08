package com.campusbook.dto.response;

public record ResetTokenResponse(
        String email,
        String resetToken,
        long expiresInMinutes
) {
}
