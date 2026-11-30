package com.campusbook.repository;

import com.campusbook.entity.Room;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RoomRepository extends MongoRepository<Room, String> {

    boolean existsByBuildingIgnoreCaseAndNameIgnoreCase(String building, String name);

    Optional<Room> findByBuildingIgnoreCaseAndNameIgnoreCase(String building, String name);
}
