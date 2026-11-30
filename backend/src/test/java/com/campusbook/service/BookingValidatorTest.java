package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.campusbook.config.AppProperties;
import com.campusbook.dto.request.BookingRequest;
import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.repository.BookingRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingValidatorTest {

    @Mock
    private BookingRepository bookingRepository;

    private AppProperties appProperties;
    // 2026-11-20T10:00:00 Europe/Berlin (Friday)
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneId.of("Europe/Berlin"));
    private BookingValidator validator;
    private Room activeRoom;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getOpeningHours().setStart(LocalTime.of(8, 0));
        appProperties.getOpeningHours().setEnd(LocalTime.of(20, 0));
        appProperties.getOpeningHours().setDays(List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        ));
        appProperties.getBooking().setMinDurationMinutes(30);
        appProperties.getBooking().setMaxDurationMinutes(240);
        appProperties.getBooking().setMaxDaysAhead(30);
        appProperties.getBooking().setMaxActivePerUser(3);
        appProperties.getBooking().setCancelCutoffMinutes(60);

        validator = new BookingValidator(appProperties, bookingRepository, clock);

        activeRoom = new Room("Room 101", "Science Hall", "1", RoomType.LECTURE_ROOM, 20, null, null, false, true, null, null);
        activeRoom.setId("room-1");
    }

    @Test
    void validateNewBooking_exact30MinutesAndExactCapacity_succeeds() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 20, 12, 0);
        LocalDateTime end = LocalDateTime.of(2026, 11, 20, 12, 30);
        BookingRequest req = new BookingRequest("room-1", "Study Session", 20, start, end);

        when(bookingRepository.countByUserIdAndStatusInAndStartTimeAfter(eq("user-1"), any(), any())).thenReturn(0L);
        when(bookingRepository.findOverlappingBookings(eq("room-1"), any(), eq(start), eq(end))).thenReturn(List.of());

        assertThatCode(() -> validator.validateNewBooking(req, activeRoom, "user-1"))
                .doesNotThrowAnyException();
    }

    @Test
    void validateNewBooking_exact4Hours_succeeds() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 20, 14, 0);
        LocalDateTime end = LocalDateTime.of(2026, 11, 20, 18, 0);
        BookingRequest req = new BookingRequest("room-1", "Workshop", 10, start, end);

        when(bookingRepository.countByUserIdAndStatusInAndStartTimeAfter(eq("user-1"), any(), any())).thenReturn(0L);
        when(bookingRepository.findOverlappingBookings(eq("room-1"), any(), eq(start), eq(end))).thenReturn(List.of());

        assertThatCode(() -> validator.validateNewBooking(req, activeRoom, "user-1"))
                .doesNotThrowAnyException();
    }

    @Test
    void validateNewBooking_tooShortOrTooLong_throwsInvalidDuration() {
        BookingRequest tooShort = new BookingRequest("room-1", "Quick", 5,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 12, 29));
        BookingRequest tooLong = new BookingRequest("room-1", "Marathon", 5,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 16, 1));

        assertThatThrownBy(() -> validator.validateNewBooking(tooShort, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_BOOKING_DURATION);

        assertThatThrownBy(() -> validator.validateNewBooking(tooLong, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_BOOKING_DURATION);
    }

    @Test
    void validateNewBooking_inPastOrTooFarAhead_throwsBusinessRule() {
        BookingRequest inPast = new BookingRequest("room-1", "Past", 5,
                LocalDateTime.of(2026, 11, 20, 9, 0), LocalDateTime.of(2026, 11, 20, 10, 0));
        BookingRequest tooFar = new BookingRequest("room-1", "Future", 5,
                LocalDateTime.of(2026, 12, 21, 10, 0), LocalDateTime.of(2026, 12, 21, 11, 0));

        assertThatThrownBy(() -> validator.validateNewBooking(inPast, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BOOKING_IN_PAST);

        assertThatThrownBy(() -> validator.validateNewBooking(tooFar, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BOOKING_TOO_FAR_IN_FUTURE);
    }

    @Test
    void validateNewBooking_sundayOrOutsideHours_throwsOutsideOpeningHours() {
        // 2026-11-22 is Sunday
        BookingRequest sunday = new BookingRequest("room-1", "Sunday", 5,
                LocalDateTime.of(2026, 11, 22, 10, 0), LocalDateTime.of(2026, 11, 22, 11, 0));
        BookingRequest afterClose = new BookingRequest("room-1", "Late", 5,
                LocalDateTime.of(2026, 11, 21, 19, 30), LocalDateTime.of(2026, 11, 21, 20, 30));

        assertThatThrownBy(() -> validator.validateNewBooking(sunday, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.OUTSIDE_OPENING_HOURS);

        assertThatThrownBy(() -> validator.validateNewBooking(afterClose, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.OUTSIDE_OPENING_HOURS);
    }

    @Test
    void validateNewBooking_capacityExceededOrInactiveRoom_throwsBusinessRule() {
        BookingRequest overCap = new BookingRequest("room-1", "Crowded", 21,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 13, 0));
        assertThatThrownBy(() -> validator.validateNewBooking(overCap, activeRoom, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CAPACITY_EXCEEDED);

        Room inactive = new Room("Room 102", "Science Hall", "1", RoomType.LAB, 20, null, null, false, false, null, null);
        BookingRequest validReq = new BookingRequest("room-2", "Lab", 5,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 13, 0));
        assertThatThrownBy(() -> validator.validateNewBooking(validReq, inactive, "user-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ROOM_INACTIVE);
    }

    @Test
    void validateNewBooking_limitReachedOrOverlap_throwsConflict() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 20, 12, 0);
        LocalDateTime end = LocalDateTime.of(2026, 11, 20, 13, 0);
        BookingRequest req = new BookingRequest("room-1", "Meeting", 5, start, end);

        when(bookingRepository.countByUserIdAndStatusInAndStartTimeAfter(eq("user-1"), any(), any())).thenReturn(3L);
        assertThatThrownBy(() -> validator.validateNewBooking(req, activeRoom, "user-1"))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BOOKING_LIMIT_REACHED);

        when(bookingRepository.countByUserIdAndStatusInAndStartTimeAfter(eq("user-1"), any(), any())).thenReturn(1L);
        when(bookingRepository.findOverlappingBookings(eq("room-1"), any(), eq(start), eq(end)))
                .thenReturn(List.of(new Booking()));
        assertThatThrownBy(() -> validator.validateNewBooking(req, activeRoom, "user-1"))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BOOKING_CONFLICT);
    }

    @Test
    void validateCancellationTiming_exactly60MinutesBefore_succeeds_and59MinutesThrows() {
        Booking exact60 = new Booking("room-1", "user-1", "Meeting", 5,
                LocalDateTime.of(2026, 11, 20, 11, 0), LocalDateTime.of(2026, 11, 20, 12, 0),
                BookingStatus.APPROVED, null, null, null, null);
        assertThatCode(() -> validator.validateCancellationTiming(exact60)).doesNotThrowAnyException();

        Booking tooLate = new Booking("room-1", "user-1", "Meeting", 5,
                LocalDateTime.of(2026, 11, 20, 10, 59), LocalDateTime.of(2026, 11, 20, 12, 0),
                BookingStatus.APPROVED, null, null, null, null);
        assertThatThrownBy(() -> validator.validateCancellationTiming(tooLate))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CANCEL_TOO_LATE);
    }

    @Test
    void validateStatusTransition_enforcesAllowedTransitions() {
        assertThatCode(() -> validator.validateStatusTransition(BookingStatus.PENDING, BookingStatus.APPROVED))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validateStatusTransition(BookingStatus.APPROVED, BookingStatus.CANCELLED))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> validator.validateStatusTransition(BookingStatus.REJECTED, BookingStatus.APPROVED))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_STATUS_TRANSITION);
        assertThatThrownBy(() -> validator.validateStatusTransition(BookingStatus.CANCELLED, BookingStatus.APPROVED))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_STATUS_TRANSITION);
        assertThat(validator.determineInitialStatus(activeRoom)).isEqualTo(BookingStatus.APPROVED);
    }
}
