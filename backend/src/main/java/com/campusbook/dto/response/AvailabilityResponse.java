package com.campusbook.dto.response;

import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(
        String roomId,
        LocalDate date,
        String openingTime,
        String closingTime,
        boolean open,
        List<TimeSlotResponse> bookedSlots
) {
}
