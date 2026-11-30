package com.campusbook.repository;

import com.campusbook.entity.Booking;
import com.campusbook.entity.BookingStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface BookingRepository extends MongoRepository<Booking, String> {

    @Query("{ 'roomId': ?0, 'status': { $in: ?1 }, 'startTime': { $lt: ?3 }, 'endTime': { $gt: ?2 } }")
    List<Booking> findOverlappingBookings(
            String roomId,
            Collection<BookingStatus> statuses,
            LocalDateTime startTime,
            LocalDateTime endTime
    );

    @Query("{ 'roomId': ?0, 'status': { $in: ?1 }, 'startTime': { $lt: ?3 }, 'endTime': { $gt: ?2 }, '_id': { $ne: ?4 } }")
    List<Booking> findOverlappingBookingsExcludingId(
            String roomId,
            Collection<BookingStatus> statuses,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String excludeId
    );

    List<Booking> findByRoomIdAndStatusInAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            String roomId,
            Collection<BookingStatus> statuses,
            LocalDateTime startOfDay,
            LocalDateTime endOfDay
    );

    long countByUserIdAndStatusInAndStartTimeAfter(
            String userId,
            Collection<BookingStatus> statuses,
            LocalDateTime now
    );

    boolean existsByRoomIdAndStatusInAndStartTimeAfter(
            String roomId,
            Collection<BookingStatus> statuses,
            LocalDateTime now
    );

    Page<Booking> findByUserId(String userId, Pageable pageable);

    Page<Booking> findByUserIdAndStatus(String userId, BookingStatus status, Pageable pageable);

    List<Booking> findTop5ByUserIdAndStartTimeAfterOrderByStartTimeAsc(String userId, LocalDateTime now);

    long countByUserIdAndStatus(String userId, BookingStatus status);

    long countByStatus(BookingStatus status);

    long countByStartTimeGreaterThanEqualAndStartTimeLessThan(LocalDateTime startOfDay, LocalDateTime endOfDay);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);

    Page<Booking> findByRoomId(String roomId, Pageable pageable);

    Page<Booking> findByStatusAndRoomId(BookingStatus status, String roomId, Pageable pageable);
}
