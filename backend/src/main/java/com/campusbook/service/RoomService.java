package com.campusbook.service;

import com.campusbook.dto.request.RoomRequest;
import com.campusbook.dto.response.PageResponse;
import com.campusbook.dto.response.RoomResponse;
import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.entity.BookingStatus;
import com.campusbook.repository.BookingRepository;
import com.campusbook.repository.RoomRepository;
import com.campusbook.specification.RoomSpecifications;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RoomService {

    public static final int MAX_PAGE_SIZE = 50;

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final MongoTemplate mongoTemplate;
    private final FileStorageService fileStorageService;
    private final Clock clock;

    public RoomService(
            RoomRepository roomRepository,
            BookingRepository bookingRepository,
            MongoTemplate mongoTemplate,
            FileStorageService fileStorageService,
            Clock clock
    ) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.mongoTemplate = mongoTemplate;
        this.fileStorageService = fileStorageService;
        this.clock = clock;
    }

    public PageResponse<RoomResponse> listRooms(
            int page,
            int size,
            String sort,
            String q,
            RoomType type,
            Integer minCapacity,
            String equipment,
            Boolean active,
            boolean adminView
    ) {
        int clampedPage = Math.max(page, 0);
        int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort sortOrder = RoomSpecifications.parseSort(sort);

        Query query = RoomSpecifications.buildFilterQuery(q, type, minCapacity, equipment, active, adminView);
        long totalCount = mongoTemplate.count(query, Room.class);

        query.with(PageRequest.of(clampedPage, clampedSize, sortOrder));
        List<RoomResponse> rows = mongoTemplate.find(query, Room.class).stream()
                .map(RoomResponse::from)
                .toList();

        return PageResponse.of(rows, clampedPage, clampedSize, totalCount);
    }

    public RoomResponse getRoom(String id, boolean adminView) {
        Room room = requireRoom(id);
        if (!room.isActive() && !adminView) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_NOT_FOUND, "Room not found");
        }
        return RoomResponse.from(room);
    }

    public RoomResponse createRoom(RoomRequest dto) {
        String roomName = dto.name().trim();
        String buildingName = dto.building().trim();
        ensureUniqueBuildingAndName(buildingName, roomName, null);

        Room entity = new Room(
                roomName,
                buildingName,
                normalizeOptional(dto.floor()),
                dto.type(),
                dto.capacity(),
                normalizeOptional(dto.equipment()),
                normalizeOptional(dto.description()),
                dto.requiresApproval(),
                true,
                null,
                LocalDateTime.now(clock)
        );
        return RoomResponse.from(roomRepository.save(entity));
    }

    public RoomResponse updateRoom(String id, RoomRequest dto) {
        Room entity = requireRoom(id);
        String roomName = dto.name().trim();
        String buildingName = dto.building().trim();
        ensureUniqueBuildingAndName(buildingName, roomName, id);

        entity.setName(roomName);
        entity.setBuilding(buildingName);
        entity.setFloor(normalizeOptional(dto.floor()));
        entity.setType(dto.type());
        entity.setCapacity(dto.capacity());
        entity.setEquipment(normalizeOptional(dto.equipment()));
        entity.setDescription(normalizeOptional(dto.description()));
        entity.setRequiresApproval(dto.requiresApproval());

        return RoomResponse.from(roomRepository.save(entity));
    }

    public RoomResponse setActive(String id, boolean active) {
        Room entity = requireRoom(id);
        entity.setActive(active);
        return RoomResponse.from(roomRepository.save(entity));
    }

    public void deleteRoom(String id) {
        Room entity = requireRoom(id);
        verifyDeletable(id);
        String photoToRemove = entity.getPhotoFilename();
        roomRepository.delete(entity);
        fileStorageService.deleteQuietly(photoToRemove);
    }

    public RoomResponse uploadPhoto(String id, MultipartFile multipartFile) {
        Room entity = requireRoom(id);
        String nextFile = fileStorageService.storeImage(multipartFile);
        String oldFile = entity.getPhotoFilename();

        entity.setPhotoFilename(nextFile);
        Room saved = roomRepository.save(entity);

        if (oldFile != null && !oldFile.equals(nextFile)) {
            fileStorageService.deleteQuietly(oldFile);
        }
        return RoomResponse.from(saved);
    }

    public FileStorageService.StoredPhoto getPhoto(String id, boolean adminView) {
        Room entity = requireRoom(id);
        if (!entity.isActive() && !adminView) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_NOT_FOUND, "Room not found");
        }
        if (entity.getPhotoFilename() == null || entity.getPhotoFilename().isBlank()) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_PHOTO_NOT_FOUND, "Room does not have a photo");
        }
        return fileStorageService.loadImage(entity.getPhotoFilename());
    }

    protected void verifyDeletable(String roomId) {
        LocalDateTime now = LocalDateTime.now(clock);
        boolean hasFutureBookings = bookingRepository.existsByRoomIdAndStatusInAndStartTimeAfter(
                roomId,
                List.of(BookingStatus.PENDING, BookingStatus.APPROVED),
                now
        );
        if (hasFutureBookings) {
            throw new ConflictException(
                    ErrorCode.ROOM_HAS_FUTURE_BOOKINGS,
                    "Cannot delete room with active future bookings"
            );
        }
    }

    private void ensureUniqueBuildingAndName(String building, String name, String excludeId) {
        roomRepository.findByBuildingIgnoreCaseAndNameIgnoreCase(building, name)
                .filter(found -> excludeId == null || !found.getId().equals(excludeId))
                .ifPresent(found -> {
                    throw new ConflictException(
                            ErrorCode.ROOM_ALREADY_EXISTS,
                            "Room '" + name + "' already exists in building '" + building + "'"
                    );
                });
    }

    private Room requireRoom(String id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ROOM_NOT_FOUND, "Room not found"));
    }

    private String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
