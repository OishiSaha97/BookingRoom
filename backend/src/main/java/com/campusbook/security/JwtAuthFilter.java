package com.campusbook.security;

import com.campusbook.entity.User;
import com.campusbook.exception.ErrorCode;
import com.campusbook.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;

    public JwtAuthFilter(
            JwtService jwtService,
            UserRepository userRepository,
            RestAuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (!StringUtils.hasText(token)) {
            authenticationEntryPoint.writeError(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.INVALID_TOKEN,
                    "Invalid or expired token",
                    request.getRequestURI()
            );
            return;
        }

        String email;
        try {
            email = jwtService.extractEmail(token);
        } catch (JwtException | IllegalArgumentException ex) {
            authenticationEntryPoint.writeError(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.INVALID_TOKEN,
                    "Invalid or expired token",
                    request.getRequestURI()
            );
            return;
        }

        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            authenticationEntryPoint.writeError(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.INVALID_TOKEN,
                    "Invalid or expired token",
                    request.getRequestURI()
            );
            return;
        }

        User user = userOpt.get();
        if (!user.isEnabled()) {
            authenticationEntryPoint.writeError(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.ACCOUNT_DISABLED,
                    "Account is disabled",
                    request.getRequestURI()
            );
            return;
        }

        SecurityUser principal = new SecurityUser(user);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}
