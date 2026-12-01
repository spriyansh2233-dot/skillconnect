package com.skillconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.skillconnect.auth.dto.AuthResponse;
import com.skillconnect.auth.dto.LoginRequest;
import com.skillconnect.auth.dto.RegisterRequest;
import com.skillconnect.auth.entity.Role;
import com.skillconnect.auth.entity.User;
import com.skillconnect.auth.exception.DuplicateEmailException;
import com.skillconnect.auth.exception.InvalidCredentialsException;
import com.skillconnect.auth.repository.UserRepository;
import com.skillconnect.auth.security.JwtService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_shouldCreateStudentWithHashedPasswordAndReturnToken() {
        RegisterRequest request = new RegisterRequest("  Aarav Sharma ", "Aarav@Example.com ", "Secret123");

        when(userRepository.existsByEmail("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("$2a$10$hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token-123");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User persisted = userCaptor.getValue();
        assertThat(persisted.getFullName()).isEqualTo("Aarav Sharma");
        assertThat(persisted.getEmail()).isEqualTo("aarav@example.com");
        assertThat(persisted.getPassword()).isEqualTo("$2a$10$hashedPassword");
        assertThat(persisted.getRole()).isEqualTo(Role.STUDENT);

        assertThat(response.token()).isEqualTo("jwt-token-123");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(86400000L);
        assertThat(response.user().id()).isEqualTo(1L);
        assertThat(response.user().role()).isEqualTo(Role.STUDENT);
    }

    @Test
    void register_shouldThrowDuplicateEmailException_whenEmailExists() {
        RegisterRequest request = new RegisterRequest("Aarav Sharma", "aarav@example.com", "Secret123");
        when(userRepository.existsByEmail("aarav@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("aarav@example.com");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsValid() {
        LoginRequest request = new LoginRequest("Aarav@Example.com", "Secret123");
        User user = new User("Aarav Sharma", "aarav@example.com", "$2a$10$hashed", Role.STUDENT);
        user.setId(10L);
        user.setCreatedAt(LocalDateTime.now());

        when(userRepository.findByEmail("aarav@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Secret123", "$2a$10$hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("valid-jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("valid-jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("aarav@example.com");
    }

    @Test
    void login_shouldThrowInvalidCredentialsException_whenPasswordInvalid() {
        LoginRequest request = new LoginRequest("aarav@example.com", "WrongPass");
        User user = new User("Aarav Sharma", "aarav@example.com", "$2a$10$hashed", Role.STUDENT);

        when(userRepository.findByEmail("aarav@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass", "$2a$10$hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void login_shouldThrowInvalidCredentialsException_whenUserNotFound() {
        LoginRequest request = new LoginRequest("missing@example.com", "Secret123");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(passwordEncoder, never()).matches(any(), any());
    }
}
