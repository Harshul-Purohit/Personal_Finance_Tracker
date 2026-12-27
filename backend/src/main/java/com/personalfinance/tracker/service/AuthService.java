package com.personalfinance.tracker.service;

import com.personalfinance.tracker.dto.AuthResponse;
import com.personalfinance.tracker.dto.LoginRequest;
import com.personalfinance.tracker.dto.RegisterRequest;
import com.personalfinance.tracker.dto.UserResponse;
import com.personalfinance.tracker.exception.DuplicateEmailException;
import com.personalfinance.tracker.exception.InvalidCredentialsException;
import com.personalfinance.tracker.exception.UserNotFoundException;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.UserRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import com.personalfinance.tracker.security.JwtService;
import java.time.Instant;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Handles user registration, credential authentication, JWT issuance, and current-user lookup.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {
        String normalizedEmail = User.normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException("An account with this email already exists");
        }

        Instant now = Instant.now();
        String hashedPassword = passwordEncoder.encode(request.password());
        User user = new User(request.name(), normalizedEmail, hashedPassword, now, now);

        try {
            User savedUser = userRepository.save(user);
            return toUserResponse(savedUser);
        } catch (DuplicateKeyException ex) {
            throw new DuplicateEmailException("An account with this email already exists");
        }
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = User.normalizeEmail(request.email());
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (!(authentication.getPrincipal() instanceof AuthenticatedUser authenticatedUser)) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(authenticatedUser);
        UserResponse userResponse = new UserResponse(
                authenticatedUser.getId(),
                authenticatedUser.getName(),
                authenticatedUser.getEmail()
        );
        return new AuthResponse(token, "Bearer", userResponse);
    }

    public UserResponse getCurrentUser(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null || authenticatedUser.getId() == null) {
            throw new InvalidCredentialsException("Authentication is required");
        }

        User user = userRepository.findById(authenticatedUser.getId())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user account was not found"));
        return toUserResponse(user);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
