package com.campusbook.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifySecurityAnswerRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @NotBlank(message = "Security question is required")
        @Size(max = 255, message = "Security question must be at most 255 characters")
        String securityQuestion,

        @NotBlank(message = "Security answer is required")
        @Size(min = 2, max = 120, message = "Security answer must be between 2 and 120 characters")
        String securityAnswer
) {
}
