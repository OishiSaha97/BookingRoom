package com.campusbook.controller;

import com.campusbook.dto.request.ForgotPasswordQuestionRequest;
import com.campusbook.dto.request.LoginRequest;
import com.campusbook.dto.request.RegisterRequest;
import com.campusbook.dto.request.ResetPasswordRequest;
import com.campusbook.dto.request.VerifySecurityAnswerRequest;
import com.campusbook.dto.response.AuthResponse;
import com.campusbook.dto.response.ResetTokenResponse;
import com.campusbook.dto.response.SecurityQuestionResponse;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User registration, login, and password recovery")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Register a new user account")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User registered successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "409", description = "Email already exists")
    })
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Authenticate user and obtain JWT access token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials"),
            @ApiResponse(responseCode = "403", description = "Account disabled")
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/forgot-password/question")
    @SecurityRequirements
    @Operation(summary = "Fetch user's security questions in random order for password recovery")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Security questions returned"),
            @ApiResponse(responseCode = "400", description = "No security questions configured"),
            @ApiResponse(responseCode = "403", description = "Account disabled"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "429", description = "Temporarily banned due to failed attempts")
    })
    public ResponseEntity<SecurityQuestionResponse> getSecurityQuestion(
            @Valid @RequestBody ForgotPasswordQuestionRequest request
    ) {
        return ResponseEntity.ok(authService.getSecurityQuestion(request));
    }

    @PostMapping("/forgot-password/verify")
    @SecurityRequirements
    @Operation(summary = "Verify a security answer and issue a 15-minute one-time reset token (5 wrong attempts in 5 min triggers a 1-hour ban)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Answer verified; one-time reset token issued"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Incorrect security answer"),
            @ApiResponse(responseCode = "403", description = "Account disabled"),
            @ApiResponse(responseCode = "404", description = "Account not found"),
            @ApiResponse(responseCode = "429", description = "Banned for 1 hour after 5 failed attempts in 5 minutes")
    })
    public ResponseEntity<ResetTokenResponse> verifySecurityAnswer(
            @Valid @RequestBody VerifySecurityAnswerRequest request
    ) {
        return ResponseEntity.ok(authService.verifySecurityAnswer(request));
    }

    @PostMapping("/forgot-password/reset")
    @SecurityRequirements
    @Operation(summary = "Set a new password using a valid one-time reset token")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password reset successful"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired reset token"),
            @ApiResponse(responseCode = "403", description = "Account disabled"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }
}
