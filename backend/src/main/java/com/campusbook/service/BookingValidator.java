package com.campusbook.service;

import com.campusbook.config.AppProperties;
import com.campusbook.dto.request.BookingRequest;
import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import com.campusbook.entity.Room;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.repository.BookingRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BookingValidator {

    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.APPROVED
    );

    private final AppProperties appProperties;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public BookingValidator(
            AppProperties appProperties,
            BookingRepository bookingRepository,
            Clock clock
    ) {
        this.appProperties = appProperties;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    public void validateNewBooking(BookingRequest request, Room room, String userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = request.startTime();
        LocalDateTime end = request.endTime();

        // BR-5: Room is active
        if (!room.isActive()) {
            throw new BusinessRuleException(ErrorCode.ROOM_INACTIVE, "Room is inactive and cannot be booked");
        }

        // BR-4: Attendees at least 1 and at most room capacity
        if (request.attendees() == null || request.attendees() < 1) {
            throw new BusinessRuleException(ErrorCode.BAD_REQUEST, "Attendees must be at least 1");
        }
        if (request.attendees() > room.getCapacity()) {
            throw new BusinessRuleException(
                    ErrorCode.CAPACITY_EXCEEDED,
                    "Attendees (" + request.attendees() + ") exceeds room capacity (" + room.getCapacity() + ")"
            );
        }

        // BR-1: End is after start, duration between 30 mins and 4 hours
        if (end == null || start == null || !end.isAfter(start)) {
            throw new BusinessRuleException(
                    ErrorCode.INVALID_BOOKING_DURATION,
                    "End time must be strictly after start time"
            );
        }
        long durationMinutes = Duration.between(start, end).toMinutes();
        int minDuration = appProperties.getBooking().getMinDurationMinutes();
        int maxDuration = appProperties.getBooking().getMaxDurationMinutes();
        if (durationMinutes < minDuration || durationMinutes > maxDuration) {
            throw new BusinessRuleException(
                    ErrorCode.INVALID_BOOKING_DURATION,
                    "Booking duration must be between " + minDuration + " and " + maxDuration + " minutes"
            );
        }

        // BR-2: Start is in the future and at most 30 days ahead
        if (!start.isAfter(now)) {
            throw new BusinessRuleException(
                    ErrorCode.BOOKING_IN_PAST,
                    "Booking start time must be in the future"
            );
        }
        int maxDays = appProperties.getBooking().getMaxDaysAhead();
        if (start.isAfter(now.plusDays(maxDays))) {
            throw new BusinessRuleException(
                    ErrorCode.BOOKING_TOO_FAR_IN_FUTURE,
                    "Bookings cannot be scheduled more than " + maxDays + " days in advance"
            );
        }

        // BR-3: Single calendar day, inside opening hours (Mon-Sat, 08:00-20:00)
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BusinessRuleException(
                    ErrorCode.OUTSIDE_OPENING_HOURS,
                    "Booking must start and end on the same calendar day"
            );
        }
        var openingConfig = appProperties.getOpeningHours();
        if (!openingConfig.getDays().contains(start.getDayOfWeek())) {
            throw new BusinessRuleException(
                    ErrorCode.OUTSIDE_OPENING_HOURS,
                    "Campus is closed on " + start.getDayOfWeek()
            );
        }
        LocalTime openTime = openingConfig.getStart();
        LocalTime closeTime = openingConfig.getEnd();
        if (start.toLocalTime().isBefore(openTime) || end.toLocalTime().isAfter(closeTime)) {
            throw new BusinessRuleException(
                    ErrorCode.OUTSIDE_OPENING_HOURS,
                    "Booking must be between opening hours (" + openTime + " - " + closeTime + ")"
            );
        }

        // BR-7: User can have at most 3 future PENDING/APPROVED bookings
        long futureCount = bookingRepository.countByUserIdAndStatusInAndStartTimeAfter(userId, ACTIVE_STATUSES, now);
        int maxActive = appProperties.getBooking().getMaxActivePerUser();
        if (futureCount >= maxActive) {
            throw new ConflictException(
                    ErrorCode.BOOKING_LIMIT_REACHED,
                    "You have reached the maximum limit of " + maxActive + " active future bookings"
            );
        }

        // BR-6: No overlap with PENDING or APPROVED bookings of the same room
        List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                room.getId(),
                ACTIVE_STATUSES,
                start,
                end
        );
        if (!overlapping.isEmpty()) {
            throw new ConflictException(
                    ErrorCode.BOOKING_CONFLICT,
                    "The room is already booked for this time"
            );
        }
    }

    public void validateStatusTransition(BookingStatus current, BookingStatus target) {
        boolean valid = switch (current) {
            case PENDING -> target == BookingStatus.APPROVED
                    || target == BookingStatus.REJECTED
                    || target == BookingStatus.CANCELLED;
            case APPROVED -> target == BookingStatus.CANCELLED;
            case REJECTED, CANCELLED -> false;
        };

        if (!valid) {
            throw new ConflictException(
                    ErrorCode.INVALID_STATUS_TRANSITION,
                    "Cannot transition booking status from " + current + " to " + target
            );
        }
    }

    public void validateCancellationTiming(Booking booking) {
        LocalDateTime now = LocalDateTime.now(clock);
        int cutoffMinutes = appProperties.getBooking().getCancelCutoffMinutes();
        LocalDateTime latestCancelTime = booking.getStartTime().minusMinutes(cutoffMinutes);

        if (now.isAfter(latestCancelTime)) {
            throw new ConflictException(
                    ErrorCode.CANCEL_TOO_LATE,
                    "Bookings can only be cancelled at least " + cutoffMinutes + " minutes before start time"
            );
        }
    }

    public BookingStatus determineInitialStatus(Room room) {
        return room.isRequiresApproval() ? BookingStatus.PENDING : BookingStatus.APPROVED;
    }
}
