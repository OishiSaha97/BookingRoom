package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusbook.config.AppProperties;
import com.campusbook.dto.request.BookingRequest;
import com.campusbook.dto.response.BookingResponse;
import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import com.campusbook.entity.Role;
import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.entity.User;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.repository.BookingRepository;
import com.campusbook.repository.RoomRepository;
import com.campusbook.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookingValidator bookingValidator;

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T09:00:00Z"), ZoneId.of("Europe/Berlin"));
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(
                bookingRepository,
                roomRepository,
                userRepository,
                bookingValidator,
                new AppProperties(),
                clock
        );
    }

    @Test
    void createBooking_setsInitialStatusFromValidator() {
        Room room = new Room("Room 101", "Main", "1", RoomType.MEETING_ROOM, 10, null, null, true, true, null, null);
        room.setId("room-1");
        User user = new User("u@test.local", "hash", "Test User", Role.USER, true, null);
        user.setId("user-1");

        LocalDateTime start = LocalDateTime.of(2026, 11, 20, 12, 0);
        LocalDateTime end = LocalDateTime.of(2026, 11, 20, 13, 0);
        BookingRequest req = new BookingRequest("room-1", "Team Sync", 4, start, end);

        when(roomRepository.findById("room-1")).thenReturn(Optional.of(room));
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(bookingValidator.determineInitialStatus(room)).thenReturn(BookingStatus.PENDING);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId("b-1");
            return b;
        });

        BookingResponse resp = bookingService.createBooking(req, "user-1");
        assertThat(resp.id()).isEqualTo("b-1");
        assertThat(resp.status()).isEqualTo(BookingStatus.PENDING);
        verify(bookingValidator).validateNewBooking(req, room, "user-1");
    }

    @Test
    void getBookingById_otherUser_throwsNotFound_adminSucceeds() {
        Booking booking = new Booking("room-1", "owner-1", "Sync", 2,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 13, 0),
                BookingStatus.PENDING, null, null, null, null);
        booking.setId("b-1");

        when(bookingRepository.findById("b-1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.getBookingById("b-1", "other-user", false))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BOOKING_NOT_FOUND);

        BookingResponse adminResp = bookingService.getBookingById("b-1", "admin-1", true);
        assertThat(adminResp.id()).isEqualTo("b-1");
    }

    @Test
    void rejectBooking_shortComment_throwsBusinessRule_validComment_succeeds() {
        Booking booking = new Booking("room-1", "owner-1", "Sync", 2,
                LocalDateTime.of(2026, 11, 20, 12, 0), LocalDateTime.of(2026, 11, 20, 13, 0),
                BookingStatus.PENDING, null, null, null, null);
        booking.setId("b-1");

        when(bookingRepository.findById("b-1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.rejectBooking("b-1", "no", "admin-1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.REJECTION_COMMENT_REQUIRED);

        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        BookingResponse rejected = bookingService.rejectBooking("b-1", "  Room under maintenance  ", "admin-1");
        assertThat(rejected.status()).isEqualTo(BookingStatus.REJECTED);
        assertThat(rejected.reviewComment()).isEqualTo("Room under maintenance");
        assertThat(rejected.reviewedBy()).isEqualTo("admin-1");
    }
}
