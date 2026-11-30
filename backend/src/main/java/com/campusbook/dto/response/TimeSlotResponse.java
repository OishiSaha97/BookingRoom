package com.campusbook.dto.response;

import com.campusbook.entity.BookingStatus;
import java.time.LocalDateTime;

public record TimeSlotResponse(
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status
) {
}
