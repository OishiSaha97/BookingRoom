package com.campusbook.dto.response;

import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import java.time.LocalDateTime;

public record RoomResponse(
        String id,
        String name,
        String building,
        String floor,
        RoomType type,
        int capacity,
        String equipment,
        String description,
        boolean requiresApproval,
        boolean active,
        boolean hasPhoto,
        String photoUrl,
        LocalDateTime createdAt
) {
    public static RoomResponse from(Room room) {
        boolean hasPhoto = room.getPhotoFilename() != null && !room.getPhotoFilename().isBlank();
        String photoUrl = hasPhoto ? "/api/rooms/" + room.getId() + "/photo" : null;
        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getBuilding(),
                room.getFloor(),
                room.getType(),
                room.getCapacity(),
                room.getEquipment(),
                room.getDescription(),
                room.isRequiresApproval(),
                room.isActive(),
                hasPhoto,
                photoUrl,
                room.getCreatedAt()
        );
    }
}
