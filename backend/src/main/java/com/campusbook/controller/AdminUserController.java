package com.campusbook.controller;

import com.campusbook.dto.request.UserEnabledRequest;
import com.campusbook.dto.response.PageResponse;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.security.SecurityUser;
import com.campusbook.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/admin/users")
@Tag(name = "Admin Users", description = "Admin user management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    @Operation(summary = "List users with optional search (ADMIN only)")
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String q
    ) {
        PageResponse<UserResponse> response = adminUserService.listUsers(q, page, size);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "Enable or disable a user (ADMIN only, cannot disable self)")
    public ResponseEntity<UserResponse> setUserEnabled(
            @PathVariable String id,
            @Valid @RequestBody UserEnabledRequest request,
            Authentication authentication
    ) {
        String adminId = extractUserId(authentication);
        UserResponse response = adminUserService.setUserEnabled(id, request.enabled(), adminId);
        return ResponseEntity.ok(response);
    }

    private String extractUserId(Authentication authentication) {
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        return securityUser.getId();
    }
}
