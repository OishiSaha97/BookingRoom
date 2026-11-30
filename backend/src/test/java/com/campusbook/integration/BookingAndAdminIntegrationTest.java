package com.campusbook.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusbook.dto.request.BookingRequest;
import com.campusbook.dto.request.LoginRequest;
import com.campusbook.dto.request.RegisterRequest;
import com.campusbook.dto.request.RejectBookingRequest;
import com.campusbook.dto.request.RoomRequest;
import com.campusbook.dto.request.UserEnabledRequest;
import com.campusbook.entity.RoomType;
import com.campusbook.repository.BookingRepository;
import com.campusbook.repository.RoomRepository;
import com.campusbook.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(InMemoryMongoTestConfig.class)
class BookingAndAdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    private String adminToken;
    private String userToken;
    private String userId;
    private String autoRoomId;
    private String approvalRoomId;
    private LocalDate nextMonday;

    @BeforeEach
    void setUp() throws Exception {
        bookingRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.findByEmailIgnoreCase("student.book@test.local")
                .ifPresent(userRepository::delete);

        adminToken = loginAndGetToken("admin@test.local", "AdminPassword123!");

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("student.book@test.local", "Student Booker", "Password123!"))))
                .andExpect(status().isCreated())
                .andReturn();
        userId = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("id").asText();
        userToken = loginAndGetToken("student.book@test.local", "Password123!");

        autoRoomId = createRoom("Auto Room", false);
        approvalRoomId = createRoom("Approval Room", true);

        nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    @Test
    void bookingFlow_overlapBackToBackCancelRebookAndRoomDeleteConflict() throws Exception {
        LocalDateTime start = nextMonday.atTime(10, 0);
        LocalDateTime end = nextMonday.atTime(11, 0);

        // Create booking -> APPROVED
        MvcResult createRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookingRequest(autoRoomId, "Study Group", 5, start, end))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andReturn();
        String bookingId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Overlapping -> 409 BOOKING_CONFLICT
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookingRequest(autoRoomId, "Overlap", 2, start.plusMinutes(30), end.plusMinutes(30)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("BOOKING_CONFLICT"));

        // Back-to-back (11:00 - 12:00) -> 201
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookingRequest(autoRoomId, "Back To Back", 2, end, end.plusHours(1)))))
                .andExpect(status().isCreated());

        // Delete room with active future booking -> 409 ROOM_HAS_FUTURE_BOOKINGS
        mockMvc.perform(delete("/api/rooms/" + autoRoomId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ROOM_HAS_FUTURE_BOOKINGS"));

        // Cancel first booking -> 200 CANCELLED
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Rebook same slot -> 201
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookingRequest(autoRoomId, "Rebooked", 3, start, end))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void adminWorkflow_approveRejectAndDisableUserBlocksLogin() throws Exception {
        LocalDateTime start = nextMonday.atTime(14, 0);
        LocalDateTime end = nextMonday.atTime(15, 0);

        MvcResult pendingRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BookingRequest(approvalRoomId, "Needs Approval", 4, start, end))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String pendingId = objectMapper.readTree(pendingRes.getResponse().getContentAsString()).get("id").asText();

        // USER cannot access admin endpoints -> 403
        mockMvc.perform(get("/api/admin/bookings")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Reject with <5 chars -> 400
        mockMvc.perform(patch("/api/admin/bookings/" + pendingId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RejectBookingRequest("no"))))
                .andExpect(status().isBadRequest());

        // Reject with valid comment -> 200 REJECTED
        mockMvc.perform(patch("/api/admin/bookings/" + pendingId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RejectBookingRequest("Room reserved for exam"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewComment").value("Room reserved for exam"));

        // Disable user -> blocks login
        mockMvc.perform(patch("/api/admin/users/" + userId + "/enabled")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UserEnabledRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("student.book@test.local", "Password123!"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCOUNT_DISABLED"));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private String createRoom(String name, boolean requiresApproval) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RoomRequest(name, "Main Hall", "1", RoomType.MEETING_ROOM, 20, "TV", null, requiresApproval))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}
