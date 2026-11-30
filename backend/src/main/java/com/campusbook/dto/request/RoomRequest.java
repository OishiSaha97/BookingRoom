package com.campusbook.dto.request;

import com.campusbook.entity.RoomType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomRequest(
        @NotBlank(message = "Room name is required")
        @Size(min = 2, max = 80, message = "Room name must be between 2 and 80 characters")
        String name,

        @NotBlank(message = "Building is required")
        @Size(max = 80, message = "Building must be at most 80 characters")
        String building,

        @Size(max = 30, message = "Floor must be at most 30 characters")
        String floor,

        @NotNull(message = "Room type is required")
        RoomType type,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 500, message = "Capacity must be at most 500")
        Integer capacity,

        @Size(max = 200, message = "Equipment text must be at most 200 characters")
        String equipment,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        boolean requiresApproval
) {
}
