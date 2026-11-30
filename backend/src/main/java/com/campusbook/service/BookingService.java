package com.campusbook.service;

import com.campusbook.config.AppProperties;
import com.campusbook.dto.request.BookingRequest;
import com.campusbook.dto.response.AdminDashboardResponse;
import com.campusbook.dto.response.AvailabilityResponse;
import com.campusbook.dto.response.BookingResponse;
import com.campusbook.dto.response.PageResponse;
import com.campusbook.dto.response.TimeSlotResponse;
import com.campusbook.dto.response.UserDashboardResponse;
import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import com.campusbook.entity.Room;
import com.campusbook.entity.User;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.repository.BookingRepository;
import com.campusbook.repository.RoomRepository;
import com.campusbook.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    public static final int MAX_PAGE_SIZE = 50;

    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.APPROVED
    );

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BookingValidator bookingValidator;
    private final AppProperties appProperties;
    private final Clock clock;

    public BookingService(
            BookingRepository bookingRepository,
            RoomRepository roomRepository,
            UserRepository userRepository,
            BookingValidator bookingValidator,
            AppProperties appProperties,
            Clock clock
    ) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.bookingValidator = bookingValidator;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    public BookingResponse createBooking(BookingRequest request, String userId) {
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ROOM_NOT_FOUND, "Room not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.NOT_FOUND, "User not found"));

        bookingValidator.validateNewBooking(request, room, userId);

        LocalDateTime now = LocalDateTime.now(clock);
        BookingStatus initialStatus = bookingValidator.determineInitialStatus(room);

        Booking booking = new Booking(
                room.getId(),
                user.getId(),
                request.title().trim(),
                request.attendees(),
                request.startTime(),
                request.endTime(),
                initialStatus,
                null,
                null,
                now,
                now
        );

        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved, room.getName(), room.getBuilding(), user.getFullName(), user.getEmail());
    }

    public PageResponse<BookingResponse> getMyBookings(
            String userId,
            BookingStatus statusFilter,
            int page,
            int size
    ) {
        int clampedPage = Math.max(page, 0);
        int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        PageRequest pageRequest = PageRequest.of(
                clampedPage,
                clampedSize,
                Sort.by(Sort.Direction.DESC, "startTime")
        );

        Page<Booking> pageResult;
        if (statusFilter != null) {
            pageResult = bookingRepository.findByUserIdAndStatus(userId, statusFilter, pageRequest);
        } else {
            pageResult = bookingRepository.findByUserId(userId, pageRequest);
        }

        Map<String, Room> roomCache = new HashMap<>();
        User user = userRepository.findById(userId).orElse(null);
        String userName = user != null ? user.getFullName() : "";
        String userEmail = user != null ? user.getEmail() : "";

        List<BookingResponse> content = pageResult.getContent().stream()
                .map(b -> {
                    Room room = roomCache.computeIfAbsent(b.getRoomId(), id -> roomRepository.findById(id).orElse(null));
                    String roomName = room != null ? room.getName() : "Unknown";
                    String building = room != null ? room.getBuilding() : "";
                    return BookingResponse.from(b, roomName, building, userName, userEmail);
                })
                .toList();

        return PageResponse.of(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements()
        );
    }

    public BookingResponse getBookingById(String bookingId, String currentUserId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));

        if (!isAdmin && !booking.getUserId().equals(currentUserId)) {
            throw new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found");
        }

        Room room = roomRepository.findById(booking.getRoomId()).orElse(null);
        User user = userRepository.findById(booking.getUserId()).orElse(null);

        String roomName = room != null ? room.getName() : "Unknown";
        String building = room != null ? room.getBuilding() : "";
        String userName = user != null ? user.getFullName() : "";
        String userEmail = user != null ? user.getEmail() : "";

        return BookingResponse.from(booking, roomName, building, userName, userEmail);
    }

    public BookingResponse cancelBooking(String bookingId, String currentUserId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));

        if (!booking.getUserId().equals(currentUserId)) {
            throw new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found");
        }

        bookingValidator.validateStatusTransition(booking.getStatus(), BookingStatus.CANCELLED);
        bookingValidator.validateCancellationTiming(booking);

        LocalDateTime now = LocalDateTime.now(clock);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setUpdatedAt(now);

        Booking saved = bookingRepository.save(booking);

        Room room = roomRepository.findById(saved.getRoomId()).orElse(null);
        User user = userRepository.findById(saved.getUserId()).orElse(null);
        String roomName = room != null ? room.getName() : "Unknown";
        String building = room != null ? room.getBuilding() : "";
        String userName = user != null ? user.getFullName() : "";
        String userEmail = user != null ? user.getEmail() : "";

        return BookingResponse.from(saved, roomName, building, userName, userEmail);
    }

    public AvailabilityResponse getRoomAvailability(String roomId, LocalDate date) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ROOM_NOT_FOUND, "Room not found"));

        var openingConfig = appProperties.getOpeningHours();
        boolean isOpenDay = openingConfig.getDays().contains(date.getDayOfWeek());

        String openStr = openingConfig.getStart().toString();
        String closeStr = openingConfig.getEnd().toString();

        if (!isOpenDay) {
            return new AvailabilityResponse(room.getId(), date, openStr, closeStr, false, List.of());
        }

        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();

        List<Booking> bookings = bookingRepository.findByRoomIdAndStatusInAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                room.getId(),
                ACTIVE_STATUSES,
                startOfDay,
                endOfDay
        );

        List<TimeSlotResponse> slots = bookings.stream()
                .map(b -> new TimeSlotResponse(b.getStartTime(), b.getEndTime(), b.getStatus()))
                .toList();

        return new AvailabilityResponse(room.getId(), date, openStr, closeStr, true, slots);
    }

    public UserDashboardResponse getUserDashboard(String userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> upcoming = bookingRepository.findTop5ByUserIdAndStartTimeAfterOrderByStartTimeAsc(userId, now);

        Map<String, Room> roomCache = new HashMap<>();
        User user = userRepository.findById(userId).orElse(null);
        String userName = user != null ? user.getFullName() : "";
        String userEmail = user != null ? user.getEmail() : "";

        List<BookingResponse> upcomingResponses = upcoming.stream()
                .map(b -> {
                    Room room = roomCache.computeIfAbsent(b.getRoomId(), id -> roomRepository.findById(id).orElse(null));
                    String roomName = room != null ? room.getName() : "Unknown";
                    String building = room != null ? room.getBuilding() : "";
                    return BookingResponse.from(b, roomName, building, userName, userEmail);
                })
                .toList();

        long pending = bookingRepository.countByUserIdAndStatus(userId, BookingStatus.PENDING);
        long approved = bookingRepository.countByUserIdAndStatus(userId, BookingStatus.APPROVED);
        long rejected = bookingRepository.countByUserIdAndStatus(userId, BookingStatus.REJECTED);
        long cancelled = bookingRepository.countByUserIdAndStatus(userId, BookingStatus.CANCELLED);
        long total = pending + approved + rejected + cancelled;

        return new UserDashboardResponse(upcomingResponses, pending, approved, rejected, cancelled, total);
    }

    // ===== Admin methods =====

    public PageResponse<BookingResponse> getAdminBookings(
            BookingStatus statusFilter,
            String roomIdFilter,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size
    ) {
        int clampedPage = Math.max(page, 0);
        int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        PageRequest pageRequest = PageRequest.of(
                clampedPage,
                clampedSize,
                Sort.by(Sort.Direction.DESC, "startTime")
        );

        Page<Booking> pageResult;
        if (statusFilter != null && roomIdFilter != null && !roomIdFilter.isBlank()) {
            pageResult = bookingRepository.findByStatusAndRoomId(statusFilter, roomIdFilter, pageRequest);
        } else if (statusFilter != null) {
            pageResult = bookingRepository.findByStatus(statusFilter, pageRequest);
        } else if (roomIdFilter != null && !roomIdFilter.isBlank()) {
            pageResult = bookingRepository.findByRoomId(roomIdFilter, pageRequest);
        } else {
            pageResult = bookingRepository.findAll(pageRequest);
        }

        // If date filters provided, we do in-memory filtering (simple approach for MongoDB)
        // For large datasets, a custom query would be better
        List<BookingResponse> content = pageResult.getContent().stream()
                .filter(b -> {
                    if (fromDate != null && b.getStartTime().toLocalDate().isBefore(fromDate)) return false;
                    if (toDate != null && b.getStartTime().toLocalDate().isAfter(toDate)) return false;
                    return true;
                })
                .map(this::toBookingResponse)
                .toList();

        return PageResponse.of(content, clampedPage, clampedSize, pageResult.getTotalElements());
    }

    public BookingResponse approveBooking(String bookingId, String adminUserId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));

        bookingValidator.validateStatusTransition(booking.getStatus(), BookingStatus.APPROVED);

        LocalDateTime now = LocalDateTime.now(clock);
        booking.setStatus(BookingStatus.APPROVED);
        booking.setReviewedBy(adminUserId);
        booking.setUpdatedAt(now);

        Booking saved = bookingRepository.save(booking);
        return toBookingResponse(saved);
    }

    public BookingResponse rejectBooking(String bookingId, String comment, String adminUserId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND, "Booking not found"));

        bookingValidator.validateStatusTransition(booking.getStatus(), BookingStatus.REJECTED);

        if (comment == null || comment.trim().length() < 5) {
            throw new BusinessRuleException(
                    ErrorCode.REJECTION_COMMENT_REQUIRED,
                    "Rejection comment must be at least 5 characters"
            );
        }

        LocalDateTime now = LocalDateTime.now(clock);
        booking.setStatus(BookingStatus.REJECTED);
        booking.setReviewComment(comment.trim());
        booking.setReviewedBy(adminUserId);
        booking.setUpdatedAt(now);

        Booking saved = bookingRepository.save(booking);
        return toBookingResponse(saved);
    }

    public AdminDashboardResponse getAdminDashboard() {
        LocalDateTime now = LocalDateTime.now(clock);
        long pendingBookings = bookingRepository.countByStatus(BookingStatus.PENDING);

        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = now.toLocalDate().plusDays(1).atStartOfDay();
        long todayBookings = bookingRepository.countByStartTimeGreaterThanEqualAndStartTimeLessThan(startOfDay, endOfDay);

        long totalRooms = roomRepository.count();
        long totalUsers = userRepository.count();

        return new AdminDashboardResponse(pendingBookings, todayBookings, totalRooms, totalUsers);
    }

    private BookingResponse toBookingResponse(Booking booking) {
        Room room = roomRepository.findById(booking.getRoomId()).orElse(null);
        User user = userRepository.findById(booking.getUserId()).orElse(null);
        String roomName = room != null ? room.getName() : "Unknown";
        String building = room != null ? room.getBuilding() : "";
        String userName = user != null ? user.getFullName() : "";
        String userEmail = user != null ? user.getEmail() : "";
        return BookingResponse.from(booking, roomName, building, userName, userEmail);
    }
}
