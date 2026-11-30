package com.campusbook.dto.request;

import jakarta.validation.constraints.NotNull;

public record UserEnabledRequest(
        @NotNull(message = "Enabled flag is required")
        Boolean enabled
) {
}
