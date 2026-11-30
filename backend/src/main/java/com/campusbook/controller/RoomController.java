package com.campusbook.controller;

import com.campusbook.dto.request.RoomActiveRequest;
import com.campusbook.dto.request.RoomRequest;
import com.campusbook.dto.response.PageResponse;
import com.campusbook.dto.response.RoomResponse;
import com.campusbook.entity.RoomType;
import com.campusbook.service.FileStorageService;
import com.campusbook.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/rooms")
@Tag(name = "Rooms", description = "Room catalog and room management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    @Operation(summary = "List rooms with search, filtering, sorting, and pagination")
    public ResponseEntity<PageResponse<RoomResponse>> listRooms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) RoomType type,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) String equipment,
            @RequestParam(required = false) Boolean active,
            Authentication authentication
    ) {
        PageResponse<RoomResponse> response = roomService.listRooms(
                page,
                size,
                sort,
                q,
                type,
                minCapacity,
                equipment,
                active,
                isAdmin(authentication)
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get room details by ID")
    public ResponseEntity<RoomResponse> getRoom(
            @PathVariable String id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(roomService.getRoom(id, isAdmin(authentication)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new room (ADMIN only)")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request) {
        RoomResponse created = roomService.createRoom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update room details (ADMIN only)")
    public ResponseEntity<RoomResponse> updateRoom(
            @PathVariable String id,
            @Valid @RequestBody RoomRequest request
    ) {
        return ResponseEntity.ok(roomService.updateRoom(id, request));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a room (ADMIN only)")
    public ResponseEntity<RoomResponse> setActive(
            @PathVariable String id,
            @Valid @RequestBody RoomActiveRequest request
    ) {
        return ResponseEntity.ok(roomService.setActive(id, request.active()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a room (ADMIN only)")
    public ResponseEntity<Void> deleteRoom(@PathVariable String id) {
        roomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Upload photo for a room (ADMIN only)")
    public ResponseEntity<RoomResponse> uploadPhoto(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(roomService.uploadPhoto(id, file));
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Get room photo file")
    public ResponseEntity<Resource> getPhoto(
            @PathVariable String id,
            Authentication authentication
    ) {
        FileStorageService.StoredPhoto photo = roomService.getPhoto(id, isAdmin(authentication));
        return ResponseEntity.ok()
                .contentType(photo.mediaType())
                .body(photo.resource());
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
