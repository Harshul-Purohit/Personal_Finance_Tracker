package com.personalfinance.tracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtService);
    }

    @Test
    void registerNormalizesEmailHashesPasswordAndReturnsSafeResponse() {
        RegisterRequest request = new RegisterRequest("  Test User ", "  TEST@Example.COM ", "StrongPassword123");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId("user-1");
            return saved;
        });

        UserResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User persisted = userCaptor.getValue();

        assertThat(persisted.getEmail()).isEqualTo("test@example.com");
        assertThat(persisted.getName()).isEqualTo("Test User");
        assertThat(persisted.getPassword()).isNotEqualTo("StrongPassword123");
        assertThat(passwordEncoder.matches("StrongPassword123", persisted.getPassword())).isTrue();
        assertThat(persisted.getCreatedAt()).isNotNull();
        assertThat(persisted.getUpdatedAt()).isNotNull();

        assertThat(response.id()).isEqualTo("user-1");
        assertThat(response.name()).isEqualTo("Test User");
        assertThat(response.email()).isEqualTo("test@example.com");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("Test User", "test@example.com", "StrongPassword123");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerTranslatesMongoDuplicateKeyException() {
        RegisterRequest request = new RegisterRequest("Test User", "test@example.com", "StrongPassword123");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenThrow(new DuplicateKeyException("duplicate key"));

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void loginAuthenticatesAndReturnsJwt() {
        User user = new User("Test User", "test@example.com", "hashed", Instant.now(), Instant.now());
        user.setId("user-1");
        AuthenticatedUser principal = new AuthenticatedUser(user);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(jwtService.generateToken(principal)).thenReturn("signed.jwt.token");

        AuthResponse response = authService.login(new LoginRequest("TEST@example.com", "StrongPassword123"));

        assertThat(response.token()).isEqualTo("signed.jwt.token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user()).isEqualTo(new UserResponse("user-1", "Test User", "test@example.com"));
    }

    @Test
    void loginThrowsInvalidCredentialsWhenAuthenticationFails() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("test@example.com", "WrongPass")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void getCurrentUserLoadsUserFromAuthenticatedPrincipalId() {
        User user = new User("Test User", "test@example.com", "hashed", Instant.now(), Instant.now());
        user.setId("user-1");
        AuthenticatedUser principal = new AuthenticatedUser(user);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));

        UserResponse response = authService.getCurrentUser(principal);

        assertThat(response).isEqualTo(new UserResponse("user-1", "Test User", "test@example.com"));
    }

    @Test
    void getCurrentUserThrowsWhenAccountMissing() {
        User user = new User("Test User", "test@example.com", "hashed", Instant.now(), Instant.now());
        user.setId("missing-id");
        AuthenticatedUser principal = new AuthenticatedUser(user);
        when(userRepository.findById("missing-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getCurrentUser(principal))
                .isInstanceOf(UserNotFoundException.class);
    }
}
