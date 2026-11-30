package com.campusbook.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectBookingRequest(
        @NotBlank(message = "Rejection comment is required")
        @Size(min = 5, message = "Rejection comment must be at least 5 characters")
        String comment
) {
}
