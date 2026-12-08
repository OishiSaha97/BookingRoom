package com.campusbook.service;

import com.campusbook.dto.request.ForgotPasswordQuestionRequest;
import com.campusbook.dto.request.LoginRequest;
import com.campusbook.dto.request.RegisterRequest;
import com.campusbook.dto.request.ResetPasswordRequest;
import com.campusbook.dto.request.SecurityQuestionRequest;
import com.campusbook.dto.request.VerifySecurityAnswerRequest;
import com.campusbook.dto.response.AuthResponse;
import com.campusbook.dto.response.ResetTokenResponse;
import com.campusbook.dto.response.SecurityQuestionResponse;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.entity.Role;
import com.campusbook.entity.SecurityQuestionEntry;
import com.campusbook.entity.User;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ForbiddenException;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.exception.TooManyRequestsException;
import com.campusbook.exception.UnauthorizedException;
import com.campusbook.repository.UserRepository;
import com.campusbook.security.JwtService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    public static final int MIN_SECURITY_QUESTIONS = 2;
    public static final int MAX_SECURITY_QUESTIONS = 5;
    public static final int MAX_RESET_ATTEMPTS = 5;
    public static final int RESET_WINDOW_MINUTES = 5;
    public static final int RESET_BAN_HOURS = 1;
    public static final int RESET_TOKEN_VALID_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    public UserResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS, "An account with this email already exists");
        }

        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                Role.USER,
                true,
                LocalDateTime.now(clock)
        );

        if (request.securityQuestions() != null && !request.securityQuestions().isEmpty()) {
            if (request.securityQuestions().size() < MIN_SECURITY_QUESTIONS
                    || request.securityQuestions().size() > MAX_SECURITY_QUESTIONS) {
                throw new BusinessRuleException(
                        ErrorCode.VALIDATION_ERROR,
                        "Please provide between " + MIN_SECURITY_QUESTIONS + " and " + MAX_SECURITY_QUESTIONS + " security questions"
                );
            }

            Set<String> seenQuestions = new HashSet<>();
            List<SecurityQuestionEntry> entries = new ArrayList<>();
            for (SecurityQuestionRequest sq : request.securityQuestions()) {
                String q = sq.question().trim();
                String qKey = q.toLowerCase(Locale.ROOT);
                if (!seenQuestions.add(qKey)) {
                    throw new BusinessRuleException(ErrorCode.VALIDATION_ERROR, "Security questions must be distinct");
                }
                entries.add(new SecurityQuestionEntry(q, passwordEncoder.encode(normalizeAnswer(sq.answer()))));
            }
            user.setSecurityQuestions(entries);
        }

        User saved = userRepository.save(user);
        return UserResponse.from(saved);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
        }

        if (!user.isEnabled()) {
            throw new ForbiddenException(ErrorCode.ACCOUNT_DISABLED, "Account is disabled");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    public SecurityQuestionResponse getSecurityQuestion(ForgotPasswordQuestionRequest request) {
        User user = requireActiveUserWithQuestions(request.email());
        LocalDateTime now = LocalDateTime.now(clock);
        if (user.getResetBannedUntil() != null && now.isBefore(user.getResetBannedUntil())) {
            throw new TooManyRequestsException(
                    ErrorCode.TOO_MANY_RESET_ATTEMPTS,
                    "Too many failed attempts. Please try again after 1 hour."
            );
        }

        List<String> questions = new ArrayList<>(
                user.getSecurityQuestions().stream().map(SecurityQuestionEntry::getQuestion).toList()
        );
        Collections.shuffle(questions);
        return new SecurityQuestionResponse(user.getEmail(), questions);
    }

    public ResetTokenResponse verifySecurityAnswer(VerifySecurityAnswerRequest request) {
        User user = requireActiveUserWithQuestions(request.email());
        LocalDateTime now = LocalDateTime.now(clock);

        if (user.getResetBannedUntil() != null) {
            if (now.isBefore(user.getResetBannedUntil())) {
                throw new TooManyRequestsException(
                        ErrorCode.TOO_MANY_RESET_ATTEMPTS,
                        "Too many failed attempts. Please try again after 1 hour."
                );
            }
            user.setResetBannedUntil(null);
            user.setResetAttemptCount(0);
            user.setResetAttemptWindowStart(null);
        }

        LocalDateTime windowStart = user.getResetAttemptWindowStart();
        if (windowStart == null || !now.isBefore(windowStart.plusMinutes(RESET_WINDOW_MINUTES))) {
            user.setResetAttemptWindowStart(now);
            user.setResetAttemptCount(0);
        }

        String requestedQuestion = request.securityQuestion().trim();
        SecurityQuestionEntry matchedEntry = user.getSecurityQuestions().stream()
                .filter(entry -> entry.getQuestion().equalsIgnoreCase(requestedQuestion))
                .findFirst()
                .orElse(null);

        boolean answerCorrect = matchedEntry != null
                && passwordEncoder.matches(normalizeAnswer(request.securityAnswer()), matchedEntry.getAnswerHash());

        if (!answerCorrect) {
            int nextCount = user.getResetAttemptCount() + 1;
            if (nextCount >= MAX_RESET_ATTEMPTS) {
                user.setResetBannedUntil(now.plusHours(RESET_BAN_HOURS));
                user.setResetAttemptCount(0);
                user.setResetAttemptWindowStart(null);
                userRepository.save(user);
                throw new TooManyRequestsException(
                        ErrorCode.TOO_MANY_RESET_ATTEMPTS,
                        "Too many failed attempts within 5 minutes. Password reset is locked for 1 hour."
                );
            }
            user.setResetAttemptCount(nextCount);
            userRepository.save(user);
            throw new UnauthorizedException(ErrorCode.INVALID_SECURITY_ANSWER, "Incorrect security answer");
        }

        String rawToken = UUID.randomUUID().toString();
        user.setResetTokenHash(passwordEncoder.encode(rawToken));
        user.setResetTokenExpiresAt(now.plusMinutes(RESET_TOKEN_VALID_MINUTES));
        user.setResetAttemptCount(0);
        user.setResetAttemptWindowStart(null);
        user.setResetBannedUntil(null);
        userRepository.save(user);

        return new ResetTokenResponse(user.getEmail(), rawToken, RESET_TOKEN_VALID_MINUTES);
    }

    public void resetPassword(ResetPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.NOT_FOUND, "No account found with this email"));

        if (!user.isEnabled()) {
            throw new ForbiddenException(ErrorCode.ACCOUNT_DISABLED, "Account is disabled");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (user.getResetTokenHash() == null
                || user.getResetTokenExpiresAt() == null
                || !now.isBefore(user.getResetTokenExpiresAt())
                || !passwordEncoder.matches(request.resetToken(), user.getResetTokenHash())) {
            throw new UnauthorizedException(ErrorCode.INVALID_RESET_TOKEN, "Reset token is invalid or expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
    }

    private User requireActiveUserWithQuestions(String rawEmail) {
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.NOT_FOUND, "No account found with this email"));

        if (!user.isEnabled()) {
            throw new ForbiddenException(ErrorCode.ACCOUNT_DISABLED, "Account is disabled");
        }

        if (user.getSecurityQuestions() == null || user.getSecurityQuestions().isEmpty()) {
            throw new BusinessRuleException(
                    ErrorCode.SECURITY_QUESTION_NOT_SET,
                    "No security questions are configured for this account"
            );
        }
        return user;
    }

    private String normalizeAnswer(String answer) {
        return answer.trim().toLowerCase(Locale.ROOT);
    }
}
