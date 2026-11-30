package com.campusbook.entity;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "rooms")
@CompoundIndex(name = "uk_rooms_building_name", def = "{'building': 1, 'name': 1}", unique = true)
public class Room {

    @Id
    private String id;

    private String name;

    private String building;

    private String floor;

    private RoomType type;

    private int capacity;

    private String equipment;

    private String description;

    @Field("requires_approval")
    private boolean requiresApproval;

    private boolean active = true;

    @Field("photo_filename")
    private String photoFilename;

    @Field("created_at")
    private LocalDateTime createdAt;

    public Room() {
    }

    public Room(
            String name,
            String building,
            String floor,
            RoomType type,
            int capacity,
            String equipment,
            String description,
            boolean requiresApproval,
            boolean active,
            String photoFilename,
            LocalDateTime createdAt
    ) {
        this.name = name;
        this.building = building;
        this.floor = floor;
        this.type = type;
        this.capacity = capacity;
        this.equipment = equipment;
        this.description = description;
        this.requiresApproval = requiresApproval;
        this.active = active;
        this.photoFilename = photoFilename;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public String getFloor() {
        return floor;
    }

    public void setFloor(String floor) {
        this.floor = floor;
    }

    public RoomType getType() {
        return type;
    }

    public void setType(RoomType type) {
        this.type = type;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getEquipment() {
        return equipment;
    }

    public void setEquipment(String equipment) {
        this.equipment = equipment;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isRequiresApproval() {
        return requiresApproval;
    }

    public void setRequiresApproval(boolean requiresApproval) {
        this.requiresApproval = requiresApproval;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getPhotoFilename() {
        return photoFilename;
    }

    public void setPhotoFilename(String photoFilename) {
        this.photoFilename = photoFilename;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
