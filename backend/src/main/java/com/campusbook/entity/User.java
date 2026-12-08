package com.campusbook.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String email;

    @Field("password_hash")
    private String passwordHash;

    @Field("full_name")
    private String fullName;

    private Role role;

    private boolean enabled = true;

    @Field("created_at")
    private LocalDateTime createdAt;

    @Field("security_questions")
    private List<SecurityQuestionEntry> securityQuestions = new ArrayList<>();

    @Field("reset_attempt_window_start")
    private LocalDateTime resetAttemptWindowStart;

    @Field("reset_attempt_count")
    private int resetAttemptCount;

    @Field("reset_banned_until")
    private LocalDateTime resetBannedUntil;

    @Field("reset_token_hash")
    private String resetTokenHash;

    @Field("reset_token_expires_at")
    private LocalDateTime resetTokenExpiresAt;

    public User() {
    }

    public User(String email, String passwordHash, String fullName, Role role, boolean enabled, LocalDateTime createdAt) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.enabled = enabled;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<SecurityQuestionEntry> getSecurityQuestions() {
        return securityQuestions;
    }

    public void setSecurityQuestions(List<SecurityQuestionEntry> securityQuestions) {
        this.securityQuestions = securityQuestions != null ? securityQuestions : new ArrayList<>();
    }

    public LocalDateTime getResetAttemptWindowStart() {
        return resetAttemptWindowStart;
    }

    public void setResetAttemptWindowStart(LocalDateTime resetAttemptWindowStart) {
        this.resetAttemptWindowStart = resetAttemptWindowStart;
    }

    public int getResetAttemptCount() {
        return resetAttemptCount;
    }

    public void setResetAttemptCount(int resetAttemptCount) {
        this.resetAttemptCount = resetAttemptCount;
    }

    public LocalDateTime getResetBannedUntil() {
        return resetBannedUntil;
    }

    public void setResetBannedUntil(LocalDateTime resetBannedUntil) {
        this.resetBannedUntil = resetBannedUntil;
    }

    public String getResetTokenHash() {
        return resetTokenHash;
    }

    public void setResetTokenHash(String resetTokenHash) {
        this.resetTokenHash = resetTokenHash;
    }

    public LocalDateTime getResetTokenExpiresAt() {
        return resetTokenExpiresAt;
    }

    public void setResetTokenExpiresAt(LocalDateTime resetTokenExpiresAt) {
        this.resetTokenExpiresAt = resetTokenExpiresAt;
    }
}
