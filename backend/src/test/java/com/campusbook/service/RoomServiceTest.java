package com.campusbook.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusbook.dto.request.RoomRequest;
import com.campusbook.dto.response.RoomResponse;
import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.repository.BookingRepository;
import com.campusbook.repository.RoomRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private FileStorageService fileStorageService;

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T10:00:00Z"), ZoneId.of("Europe/Berlin"));

    private RoomService roomService;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(roomRepository, bookingRepository, mongoTemplate, fileStorageService, clock);
    }

    @Test
    void createRoom_success() {
        RoomRequest request = new RoomRequest(
                "Room 101",
                "Science Hall",
                "1st Floor",
                RoomType.LECTURE_ROOM,
                60,
                "Projector, Whiteboard",
                "Large lecture room",
                true
        );

        when(roomRepository.findByBuildingIgnoreCaseAndNameIgnoreCase("Science Hall", "Room 101"))
                .thenReturn(Optional.empty());
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
            Room r = invocation.getArgument(0);
            r.setId("room-id-1");
            return r;
        });

        RoomResponse response = roomService.createRoom(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo("room-id-1");
        assertThat(response.name()).isEqualTo("Room 101");
        assertThat(response.building()).isEqualTo("Science Hall");
        assertThat(response.capacity()).isEqualTo(60);
        assertThat(response.requiresApproval()).isTrue();
        assertThat(response.active()).isTrue();
    }

    @Test
    void createRoom_duplicateBuildingAndName_throwsConflict() {
        RoomRequest request = new RoomRequest(
                "Room 101",
                "Science Hall",
                null,
                RoomType.LAB,
                30,
                null,
                null,
                false
        );

        Room existing = new Room("Room 101", "Science Hall", null, RoomType.LAB, 30, null, null, false, true, null, null);
        existing.setId("r-existing");

        when(roomRepository.findByBuildingIgnoreCaseAndNameIgnoreCase("Science Hall", "Room 101"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> roomService.createRoom(request))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ROOM_ALREADY_EXISTS);

        verify(roomRepository, never()).save(any());
    }

    @Test
    void getRoom_inactive_asUser_throwsNotFound() {
        Room room = new Room("Lab 2", "Tech Center", "2", RoomType.LAB, 25, null, null, false, false, null, null);
        room.setId("r-inactive");

        when(roomRepository.findById("r-inactive")).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomService.getRoom("r-inactive", false))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ROOM_NOT_FOUND);
    }

    @Test
    void getRoom_inactive_asAdmin_returnsRoom() {
        Room room = new Room("Lab 2", "Tech Center", "2", RoomType.LAB, 25, null, null, false, false, null, null);
        room.setId("r-inactive");

        when(roomRepository.findById("r-inactive")).thenReturn(Optional.of(room));

        RoomResponse res = roomService.getRoom("r-inactive", true);
        assertThat(res.id()).isEqualTo("r-inactive");
        assertThat(res.active()).isFalse();
    }

    @Test
    void updateRoom_duplicateConflict_throwsConflict() {
        Room existing = new Room("Room 101", "Science Hall", "1", RoomType.LECTURE_ROOM, 50, null, null, false, true, null, null);
        existing.setId("r1");

        Room conflicting = new Room("Room 102", "Science Hall", "1", RoomType.LECTURE_ROOM, 50, null, null, false, true, null, null);
        conflicting.setId("r2");

        when(roomRepository.findById("r1")).thenReturn(Optional.of(existing));
        when(roomRepository.findByBuildingIgnoreCaseAndNameIgnoreCase("Science Hall", "Room 102"))
                .thenReturn(Optional.of(conflicting));

        RoomRequest update = new RoomRequest("Room 102", "Science Hall", "1", RoomType.LECTURE_ROOM, 50, null, null, false);

        assertThatThrownBy(() -> roomService.updateRoom("r1", update))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ROOM_ALREADY_EXISTS);
    }

    @Test
    void listRooms_invalidSortField_throwsBusinessRuleException() {
        assertThatThrownBy(() -> roomService.listRooms(0, 10, "password,asc", null, null, null, null, null, true))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_SORT_FIELD);
    }

    @Test
    void uploadPhoto_replacesOldPhotoAndDeletesOldFile() {
        Room room = new Room("Room A", "Main Hall", "1", RoomType.MEETING_ROOM, 10, null, null, false, true, "old-uuid.jpg", null);
        room.setId("room-photo");

        when(roomRepository.findById("room-photo")).thenReturn(Optional.of(room));

        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
        when(fileStorageService.storeImage(file)).thenReturn("new-uuid.png");
        when(roomRepository.save(any(Room.class))).thenAnswer(i -> i.getArgument(0));

        RoomResponse res = roomService.uploadPhoto("room-photo", file);

        assertThat(res.hasPhoto()).isTrue();
        assertThat(res.photoUrl()).isEqualTo("/api/rooms/room-photo/photo");
        verify(fileStorageService).deleteQuietly("old-uuid.jpg");
    }

    @Test
    void deleteRoom_deletesEntityAndPhoto() {
        Room room = new Room("Room B", "Main Hall", "1", RoomType.MEETING_ROOM, 10, null, null, false, true, "room-b.jpg", null);
        room.setId("room-b");

        when(roomRepository.findById("room-b")).thenReturn(Optional.of(room));

        roomService.deleteRoom("room-b");

        verify(roomRepository).delete(room);
        verify(fileStorageService).deleteQuietly("room-b.jpg");
    }

    @Test
    void deleteRoom_withFutureBookings_throwsConflict() {
        Room room = new Room("Room C", "Main Hall", "1", RoomType.MEETING_ROOM, 10, null, null, false, true, null, null);
        room.setId("room-c");

        when(roomRepository.findById("room-c")).thenReturn(Optional.of(room));
        when(bookingRepository.existsByRoomIdAndStatusInAndStartTimeAfter(eq("room-c"), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> roomService.deleteRoom("room-c"))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ROOM_HAS_FUTURE_BOOKINGS);

        verify(roomRepository, never()).delete(any());
    }
}
