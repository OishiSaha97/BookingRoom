package com.campusbook.controller;

import com.campusbook.dto.request.RejectBookingRequest;
import com.campusbook.dto.response.AdminDashboardResponse;
import com.campusbook.dto.response.BookingResponse;
import com.campusbook.dto.response.PageResponse;
import com.campusbook.entity.BookingStatus;
import com.campusbook.security.SecurityUser;
import com.campusbook.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Admin booking management and dashboard endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AdminBookingController {

    private final BookingService bookingService;

    public AdminBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings")
    @Operation(summary = "List all bookings with filters (ADMIN only)")
    public ResponseEntity<PageResponse<BookingResponse>> listBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String roomId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        PageResponse<BookingResponse> response = bookingService.getAdminBookings(
                status, roomId, from, to, page, size
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/bookings/{id}/approve")
    @Operation(summary = "Approve a pending booking (ADMIN only)")
    public ResponseEntity<BookingResponse> approveBooking(
            @PathVariable String id,
            Authentication authentication
    ) {
        String adminId = extractUserId(authentication);
        BookingResponse response = bookingService.approveBooking(id, adminId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/bookings/{id}/reject")
    @Operation(summary = "Reject a pending booking with comment (ADMIN only)")
    public ResponseEntity<BookingResponse> rejectBooking(
            @PathVariable String id,
            @Valid @RequestBody RejectBookingRequest request,
            Authentication authentication
    ) {
        String adminId = extractUserId(authentication);
        BookingResponse response = bookingService.rejectBooking(id, request.comment(), adminId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard summary numbers (ADMIN only)")
    public ResponseEntity<AdminDashboardResponse> getAdminDashboard() {
        AdminDashboardResponse response = bookingService.getAdminDashboard();
        return ResponseEntity.ok(response);
    }

    private String extractUserId(Authentication authentication) {
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        return securityUser.getId();
    }
}
