package com.campusbook.config;

import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.repository.RoomRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.rooms", havingValue = "true", matchIfMissing = true)
public class RoomSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RoomSeeder.class);

    private final RoomRepository roomRepository;
    private final Clock clock;

    public RoomSeeder(RoomRepository roomRepository, Clock clock) {
        this.roomRepository = roomRepository;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (roomRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        List<Room> demoRooms = List.of(
                new Room(
                        "Room A.101",
                        "Building A",
                        "1",
                        RoomType.LECTURE_ROOM,
                        80,
                        "Projector, Microphone, Whiteboard",
                        "Main lecture hall with tiered seating and dual projection screens.",
                        true,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Lab 2.14",
                        "Building B",
                        "2",
                        RoomType.LAB,
                        24,
                        "Projector, PCs, Whiteboard",
                        "Computer science lab equipped with 24 dual-boot workstations.",
                        true,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Study 0.05",
                        "Library",
                        "0",
                        RoomType.STUDY_ROOM,
                        6,
                        "Whiteboard, TV Screen",
                        "Quiet group study room on the ground floor of the library.",
                        false,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Boardroom C.302",
                        "Building C",
                        "3",
                        RoomType.MEETING_ROOM,
                        16,
                        "Video Conferencing, Projector, Whiteboard",
                        "Conference room suitable for faculty meetings and project reviews.",
                        true,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Robotics Lab 1.08",
                        "Engineering Hall",
                        "1",
                        RoomType.LAB,
                        30,
                        "Workbenches, Projector, Oscilloscopes",
                        "Hardware prototyping lab with ESD-safe benches and test equipment.",
                        true,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Study Pod 2.02",
                        "Library",
                        "2",
                        RoomType.STUDY_ROOM,
                        4,
                        "Whiteboard, Power Outlets",
                        "Compact study pod for small study groups and interview prep.",
                        false,
                        true,
                        null,
                        now
                ),
                new Room(
                        "Seminar Room B.104",
                        "Building B",
                        "1",
                        RoomType.LECTURE_ROOM,
                        45,
                        "Projector, Audio System, Whiteboard",
                        "Bright seminar room with flexible table arrangement.",
                        false,
                        true,
                        null,
                        now
                )
        );

        roomRepository.saveAll(demoRooms);
        log.info("Seeded {} demo rooms.", demoRooms.size());
    }
}
