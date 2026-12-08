package com.campusbook.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campusbook.config.AdminSeeder;
import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(InMemoryMongoTestConfig.class)
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminSeeder adminSeeder;

    @Test
    void actuatorHealth_isPublicAndUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void swaggerApiDocs_isPublicAndDefinesBearerAuth() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("CampusBook Basic API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void cors_allowsConfiguredOriginAndRejectsOthers() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://unauthorized.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminSeeder_createsAdminOnceAndDoesNotDuplicate() {
        long adminsBefore = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .count();
        assertThat(adminsBefore).isEqualTo(1);

        adminSeeder.run();

        long adminsAfter = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .count();
        assertThat(adminsAfter).isEqualTo(1);
    }

    @Test
    void registerLoginProfileRoleAndDisabledUserFlow() throws Exception {
        String email = "flow-user@test.com";

        // 1. Register
        String registerBody = """
                {
                  "email": "%s",
                  "fullName": "Oishi Tester",
                  "password": "Password123!"
                }
                """.formatted(email);

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.fullName").value("Oishi Tester"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        assertThat(regResult.getResponse().getContentAsString()).doesNotContain("Password123!");

        // Verify BCrypt hash stored in DB (S1-19)
        User storedUser = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(storedUser.getPasswordHash()).startsWith("$2");

        // 2. Duplicate registration (uppercase) -> 409
        String duplicateBody = """
                {
                  "email": "FLOW-USER@TEST.COM",
                  "fullName": "Duplicate",
                  "password": "Password123!"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_ALREADY_EXISTS"));

        // 3. /users/me without token -> 401
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        // 4. Login -> 200 with JWT
        String loginBody = """
                {
                  "email": "%s",
                  "password": "Password123!"
                }
                """.formatted(email);
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("accessToken").asText();

        // 5. /users/me with token -> 200
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.fullName").value("Oishi Tester"));

        // 6. Unknown route with token -> 404 JSON error
        mockMvc.perform(get("/api/does-not-exist")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/does-not-exist"));

        // 7. Admin route as USER -> 403
        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCESS_DENIED"));

        // 8. Tampered token (SEC-01) -> 401
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String tampered = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.replace("USER", "ADMIN").getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];
        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_TOKEN"));

        // 9. Update profile name & change password (S1-17)
        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "fullName": "Oishi Updated" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Oishi Updated"));

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "currentPassword": "WrongPassword!", "newPassword": "NewPassword123!" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_CURRENT_PASSWORD"));

        mockMvc.perform(put("/api/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "currentPassword": "Password123!", "newPassword": "NewPassword123!" }
                                """))
                .andExpect(status().isNoContent());

        // 10. Disable user -> existing token rejected (401) and login rejected (403)
        storedUser = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        storedUser.setEnabled(false);
        userRepository.save(storedUser);

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("ACCOUNT_DISABLED"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "NewPassword123!" }
                                """.formatted(email)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCOUNT_DISABLED"));
    }

    @Test
    void forgotPassword_securityQuestion_rateLimitAndResetFlow() throws Exception {
        String email = "reset." + System.nanoTime() + "@campusbook.test";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": "Reset User",
                                  "password": "Password123!",
                                  "securityQuestions": [
                                    { "question": "What was the name of your first pet?", "answer": "Fluffy" },
                                    { "question": "What was your childhood nickname?", "answer": "Oishi" }
                                  ]
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/forgot-password/question")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.securityQuestions.length()").value(2));

        // Wrong answer 4 times -> 401, 5th -> 429 (1-hour ban)
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/auth/forgot-password/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "%s",
                                      "securityQuestion": "What was the name of your first pet?",
                                      "securityAnswer": "WrongPet"
                                    }
                                    """.formatted(email)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("INVALID_SECURITY_ANSWER"));
        }

        mockMvc.perform(post("/api/auth/forgot-password/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "securityQuestion": "What was the name of your first pet?",
                                  "securityAnswer": "WrongPet"
                                }
                                """.formatted(email)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("TOO_MANY_RESET_ATTEMPTS"));

        // Register a second user and test verify -> 15m one-time token -> reset -> login
        String email2 = "reset2." + System.nanoTime() + "@campusbook.test";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": "Reset User Two",
                                  "password": "Password123!",
                                  "securityQuestions": [
                                    { "question": "What is your favorite book?", "answer": "Clean Code" },
                                    { "question": "What was your first mobile phone model?", "answer": "Nokia 1100" }
                                  ]
                                }
                                """.formatted(email2)))
                .andExpect(status().isCreated());

        MvcResult verifyRes = mockMvc.perform(post("/api/auth/forgot-password/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "securityQuestion": "What is your favorite book?",
                                  "securityAnswer": "  clean code "
                                }
                                """.formatted(email2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInMinutes").value(15))
                .andReturn();

        String resetToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString())
                .get("resetToken").asText();

        mockMvc.perform(post("/api/auth/forgot-password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "resetToken": "%s", "newPassword": "UpdatedPass123!" }
                                """.formatted(email2, resetToken)))
                .andExpect(status().isNoContent());

        // Reusing the one-time token must fail
        mockMvc.perform(post("/api/auth/forgot-password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "resetToken": "%s", "newPassword": "AnotherPass123!" }
                                """.formatted(email2, resetToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_RESET_TOKEN"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "UpdatedPass123!" }
                                """.formatted(email2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
