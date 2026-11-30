package com.campusbook.dto.response;

import java.util.List;

public record UserDashboardResponse(
        List<BookingResponse> upcomingBookings,
        long pendingCount,
        long approvedCount,
        long rejectedCount,
        long cancelledCount,
        long totalBookings
) {
}
