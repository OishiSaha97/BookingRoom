package com.campusbook.controller;

import com.campusbook.dto.response.AvailabilityResponse;
import com.campusbook.dto.response.UserDashboardResponse;
import com.campusbook.security.SecurityUser;
import com.campusbook.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Dashboard", description = "Dashboard and availability endpoints")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final BookingService bookingService;

    public DashboardController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/dashboard/me")
    @Operation(summary = "Get current user's dashboard (upcoming bookings, status counts)")
    public ResponseEntity<UserDashboardResponse> getUserDashboard(Authentication authentication) {
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        UserDashboardResponse response = bookingService.getUserDashboard(securityUser.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/rooms/{roomId}/availability")
    @Operation(summary = "Get room availability for a specific date")
    public ResponseEntity<AvailabilityResponse> getRoomAvailability(
            @PathVariable String roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        AvailabilityResponse response = bookingService.getRoomAvailability(roomId, date);
        return ResponseEntity.ok(response);
    }
}
