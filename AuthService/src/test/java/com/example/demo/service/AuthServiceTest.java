package com.example.demo.service;

import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.UnauthorizedException;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtUtil = new JwtUtil(SECRET, 3_600_000L, 604_800_000L);
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    @Test
    @DisplayName("register: hashes password with BCrypt and returns access + refresh tokens")
    void register_hashesPasswordAndIssuesTokens() {
        RegisterRequest req = new RegisterRequest("grid_op", "op@gridpulse.com", "Secret@123", Role.FACILITY_MANAGER);
        when(userRepository.existsByUsername("grid_op")).thenReturn(false);
        when(userRepository.existsByEmail("op@gridpulse.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(55L);
            return u;
        });

        AuthResponse res = authService.register(req);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        String storedHash = userCaptor.getValue().getPassword();

        assertThat(storedHash).isNotEqualTo("Secret@123");
        assertThat(storedHash).startsWith("$2");
        assertThat(passwordEncoder.matches("Secret@123", storedHash)).isTrue();

        assertThat(res.getId()).isEqualTo(55L);
        assertThat(res.getUsername()).isEqualTo("grid_op");
        assertThat(res.getRole()).isEqualTo(Role.FACILITY_MANAGER);
        assertThat(jwtUtil.isAccessToken(res.getToken())).isTrue();
        assertThat(jwtUtil.isRefreshToken(res.getRefreshToken())).isTrue();
        assertThat(jwtUtil.extractRoles(res.getToken())).containsExactly("FACILITY_MANAGER");
    }

    @Test
    @DisplayName("register: throws ConflictException when username already exists")
    void register_duplicateUsername_throwsConflict() {
        RegisterRequest req = new RegisterRequest("existing", "new@gridpulse.com", "pass123", Role.USER);
        when(userRepository.existsByUsername("existing")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already taken");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("login: verifies BCrypt password and returns tokens")
    void login_validCredentials_returnsTokens() {
        User user = new User("priya", "priya@gridpulse.com", passwordEncoder.encode("password123"), Role.USER);
        user.setId(14L);
        when(userRepository.findByUsername("priya")).thenReturn(Optional.of(user));

        AuthResponse res = authService.login(new LoginRequest("priya", "password123"));

        assertThat(res.getId()).isEqualTo(14L);
        assertThat(res.getToken()).isNotBlank();
        assertThat(res.getRefreshToken()).isNotBlank();
        assertThat(jwtUtil.extractUserId(res.getToken())).isEqualTo(14L);
    }

    @Test
    @DisplayName("login: throws UnauthorizedException on wrong password")
    void login_wrongPassword_throwsUnauthorized() {
        User user = new User("priya", "priya@gridpulse.com", passwordEncoder.encode("password123"), Role.USER);
        user.setId(14L);
        when(userRepository.findByUsername("priya")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("priya", "wrongpass")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid username or password");
    }

    @Test
    @DisplayName("refresh: issues fresh access and refresh tokens for valid refresh token")
    void refresh_validRefreshToken_returnsNewTokens() {
        User user = new User("priya", "priya@gridpulse.com", passwordEncoder.encode("password123"), Role.USER);
        user.setId(14L);
        when(userRepository.findByUsername("priya")).thenReturn(Optional.of(user));

        String refreshToken = jwtUtil.generateRefreshToken(14L, "priya", "USER");
        AuthResponse refreshed = authService.refresh(refreshToken);

        assertThat(refreshed.getMessage()).isEqualTo("Token refreshed");
        assertThat(jwtUtil.isAccessToken(refreshed.getToken())).isTrue();
        assertThat(jwtUtil.isRefreshToken(refreshed.getRefreshToken())).isTrue();
        assertThat(jwtUtil.extractUserId(refreshed.getToken())).isEqualTo(14L);
    }

    @Test
    @DisplayName("refresh: rejects access tokens, expired tokens, and malformed tokens")
    void refresh_invalidOrAccessToken_throwsUnauthorized() {
        String accessToken = jwtUtil.generateToken(14L, "priya", "USER");
        JwtUtil expiredUtil = new JwtUtil(SECRET, -1_000L, -1_000L);
        String expiredRefresh = expiredUtil.generateRefreshToken(14L, "priya", "USER");

        assertThatThrownBy(() -> authService.refresh(accessToken))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> authService.refresh(expiredRefresh))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> authService.refresh("bad.token"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> authService.refresh(null))
                .isInstanceOf(UnauthorizedException.class);
    }
}
