package com.campusbook.dto.response;

import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import java.time.LocalDateTime;

public record BookingResponse(
        String id,
        String roomId,
        String roomName,
        String building,
        String userId,
        String userFullName,
        String userEmail,
        String title,
        int attendees,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status,
        String reviewComment,
        String reviewedBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BookingResponse from(Booking booking, String roomName, String building, String userFullName, String userEmail) {
        return new BookingResponse(
                booking.getId(),
                booking.getRoomId(),
                roomName,
                building,
                booking.getUserId(),
                userFullName,
                userEmail,
                booking.getTitle(),
                booking.getAttendees(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus(),
                booking.getReviewComment(),
                booking.getReviewedBy(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}
