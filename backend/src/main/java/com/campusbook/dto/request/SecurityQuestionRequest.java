package com.campusbook.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SecurityQuestionRequest(
        @NotBlank(message = "Security question is required")
        @Size(min = 5, max = 255, message = "Security question must be between 5 and 255 characters")
        String question,

        @NotBlank(message = "Security answer is required")
        @Size(min = 2, max = 120, message = "Security answer must be between 2 and 120 characters")
        String answer
) {
}
