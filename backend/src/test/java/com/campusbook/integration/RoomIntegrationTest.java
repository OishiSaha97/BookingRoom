package com.campusbook.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusbook.dto.request.RoomActiveRequest;
import com.campusbook.dto.request.RoomRequest;
import com.campusbook.entity.Role;
import com.campusbook.entity.Room;
import com.campusbook.entity.RoomType;
import com.campusbook.entity.User;
import com.campusbook.repository.RoomRepository;
import com.campusbook.repository.UserRepository;
import com.campusbook.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(InMemoryMongoTestConfig.class)
class RoomIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        userRepository.deleteAll();

        User normalUser = new User("user@test.local", passwordEncoder.encode("Password123!"), "Regular User", Role.USER, true, LocalDateTime.now());
        normalUser = userRepository.save(normalUser);
        userToken = jwtService.generateToken(normalUser);

        User adminUser = new User("admin@test.local", passwordEncoder.encode("AdminPass123!"), "System Admin", Role.ADMIN, true, LocalDateTime.now());
        adminUser = userRepository.save(adminUser);
        adminToken = jwtService.generateToken(adminUser);
    }

    @Test
    void user_canListActiveRooms_andSeeEmptyInitially() throws Exception {
        mockMvc.perform(get("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void user_cannotCreateRoom_returns403() throws Exception {
        RoomRequest request = new RoomRequest("Auditorium A", "Building 1", "Ground", RoomType.LECTURE_ROOM, 120, "Projector", null, true);

        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCESS_DENIED"));
    }

    @Test
    void admin_canCreateRoom_201() throws Exception {
        RoomRequest request = new RoomRequest("Auditorium A", "Building 1", "Ground", RoomType.LECTURE_ROOM, 120, "Projector", "Main hall", true);

        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Auditorium A"))
                .andExpect(jsonPath("$.building").value("Building 1"))
                .andExpect(jsonPath("$.capacity").value(120))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createRoom_duplicateBuildingAndName_returns409() throws Exception {
        RoomRequest req1 = new RoomRequest("Auditorium A", "Building 1", "1", RoomType.LECTURE_ROOM, 100, null, null, false);
        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        RoomRequest req2 = new RoomRequest("auditorium a", "BUILDING 1", "2", RoomType.LAB, 50, null, null, true);
        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ROOM_ALREADY_EXISTS"));
    }

    @Test
    void createRoom_invalidCapacity_returns400() throws Exception {
        RoomRequest lowCap = new RoomRequest("Room Zero", "Block B", null, RoomType.LAB, 0, null, null, false);
        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lowCap)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());

        RoomRequest highCap = new RoomRequest("Room Huge", "Block B", null, RoomType.LAB, 501, null, null, false);
        mockMvc.perform(post("/api/rooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(highCap)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void editRoom_andToggleActive_works() throws Exception {
        Room room = new Room("Lab 1", "Engineering", "1", RoomType.LAB, 30, "Computers", null, false, true, null, LocalDateTime.now());
        room = roomRepository.save(room);

        RoomRequest updateReq = new RoomRequest("Lab 1 Updated", "Engineering", "1", RoomType.LAB, 35, "Computers, Whiteboard", "Updated", true);
        mockMvc.perform(put("/api/rooms/" + room.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lab 1 Updated"))
                .andExpect(jsonPath("$.capacity").value(35));

        mockMvc.perform(patch("/api/rooms/" + room.getId() + "/active")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RoomActiveRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // User gets 404 for inactive room
        mockMvc.perform(get("/api/rooms/" + room.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ROOM_NOT_FOUND"));

        // Admin gets 200 for inactive room
        mockMvc.perform(get("/api/rooms/" + room.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void paginationAndSorting_andInvalidSort() throws Exception {
        for (int i = 1; i <= 6; i++) {
            roomRepository.save(new Room("Room " + i, "Hall A", "1", RoomType.STUDY_ROOM, 10 + i, "WiFi", null, false, true, null, LocalDateTime.now()));
        }

        mockMvc.perform(get("/api/rooms?size=2&page=0&sort=capacity,desc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].capacity").value(16))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(3));

        mockMvc.perform(get("/api/rooms?sort=hacked,asc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_SORT_FIELD"));
    }

    @Test
    void searchAndFilter_works() throws Exception {
        roomRepository.save(new Room("Chemistry Lab", "Science Tower", "2", RoomType.LAB, 24, "Fume Hood, Burner", null, true, true, null, LocalDateTime.now()));
        roomRepository.save(new Room("Seminar Room", "Main Block", "1", RoomType.MEETING_ROOM, 12, "TV, Projector", null, false, true, null, LocalDateTime.now()));

        mockMvc.perform(get("/api/rooms?q=chemistry")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Chemistry Lab"));

        mockMvc.perform(get("/api/rooms?type=LAB&minCapacity=20&equipment=fume")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Chemistry Lab"));
    }

    @Test
    void photoUpload_andGet_andValidation() throws Exception {
        Room room = roomRepository.save(new Room("Art Studio", "Design Block", "1", RoomType.STUDY_ROOM, 15, null, null, false, true, null, LocalDateTime.now()));

        // Valid PNG with magic bytes
        byte[] validPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile pngFile = new MockMultipartFile("file", "test.png", "image/png", validPng);

        // USER upload gives 403
        mockMvc.perform(multipart("/api/rooms/" + room.getId() + "/photo")
                        .file(pngFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // ADMIN upload gives 200
        MvcResult uploadResult = mockMvc.perform(multipart("/api/rooms/" + room.getId() + "/photo")
                        .file(pngFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(true))
                .andExpect(jsonPath("$.photoUrl").value("/api/rooms/" + room.getId() + "/photo"))
                .andReturn();

        // Get photo as USER returns PNG resource
        mockMvc.perform(get("/api/rooms/" + room.getId() + "/photo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE));

        // Fake image (magic bytes mismatch) gives 415
        MockMultipartFile fakeFile = new MockMultipartFile("file", "fake.jpg", "image/jpeg", new byte[]{0x4D, 0x5A, 0x00}); // MZ = exe header
        mockMvc.perform(multipart("/api/rooms/" + room.getId() + "/photo")
                        .file(fakeFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("INVALID_FILE_TYPE"));
    }

    @Test
    void deleteRoom_works() throws Exception {
        Room room = roomRepository.save(new Room("Old Room", "Block C", "1", RoomType.MEETING_ROOM, 8, null, null, false, true, null, LocalDateTime.now()));

        mockMvc.perform(delete("/api/rooms/" + room.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(roomRepository.findById(room.getId())).isEmpty();
    }
}
