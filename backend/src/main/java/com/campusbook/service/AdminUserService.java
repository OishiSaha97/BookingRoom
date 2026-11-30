package com.campusbook.service;

import com.campusbook.dto.response.PageResponse;
import com.campusbook.dto.response.UserResponse;
import com.campusbook.entity.User;
import com.campusbook.exception.ConflictException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.repository.UserRepository;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class AdminUserService {

    public static final int MAX_PAGE_SIZE = 50;

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public PageResponse<UserResponse> listUsers(String search, int page, int size) {
        int clampedPage = Math.max(page, 0);
        int clampedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        PageRequest pageRequest = PageRequest.of(
                clampedPage,
                clampedSize,
                Sort.by(Sort.Direction.ASC, "email")
        );

        Page<User> pageResult;
        if (search != null && !search.isBlank()) {
            // Escape regex special characters for safe use in MongoDB regex query
            String escaped = Pattern.quote(search.trim());
            pageResult = userRepository.searchByEmailOrName(escaped, pageRequest);
        } else {
            pageResult = userRepository.findAll(pageRequest);
        }

        List<UserResponse> content = pageResult.getContent().stream()
                .map(UserResponse::from)
                .toList();

        return PageResponse.of(content, clampedPage, clampedSize, pageResult.getTotalElements());
    }

    public UserResponse setUserEnabled(String userId, boolean enabled, String adminId) {
        if (userId.equals(adminId)) {
            throw new ConflictException(
                    ErrorCode.CONFLICT,
                    "Cannot change your own enabled status"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.NOT_FOUND, "User not found"));

        user.setEnabled(enabled);
        User saved = userRepository.save(user);
        return UserResponse.from(saved);
    }
}
