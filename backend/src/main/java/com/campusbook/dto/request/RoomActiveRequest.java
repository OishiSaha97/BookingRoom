package com.campusbook.dto.request;

import jakarta.validation.constraints.NotNull;

public record RoomActiveRequest(
        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
