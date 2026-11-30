package com.campusbook.dto.response;

public record AdminDashboardResponse(
        long pendingBookings,
        long todayBookings,
        long totalRooms,
        long totalUsers
) {
}
