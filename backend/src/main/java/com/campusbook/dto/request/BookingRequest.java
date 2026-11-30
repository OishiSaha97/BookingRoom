package com.campusbook.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record BookingRequest(
        @NotBlank(message = "Room ID is required")
        String roomId,

        @NotBlank(message = "Title is required")
        @Size(min = 3, max = 80, message = "Title must be between 3 and 80 characters")
        String title,

        @NotNull(message = "Attendees count is required")
        @Min(value = 1, message = "Attendees must be at least 1")
        Integer attendees,

        @NotNull(message = "Start time is required")
        LocalDateTime startTime,

        @NotNull(message = "End time is required")
        LocalDateTime endTime
) {
}
