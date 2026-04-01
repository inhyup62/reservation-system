package com.reservation.service;

import com.reservation.dto.AuthDto;
import com.reservation.entity.User;
import com.reservation.repository.UserRepository;
import com.reservation.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthService authService;

    // ---- register ----

    @Test
    @DisplayName("회원가입 성공 - 토큰 포함 응답 반환")
    void register_withNewEmail_returnsAuthResponse() {
        // Arrange
        AuthDto.RegisterRequest request = new AuthDto.RegisterRequest();
        request.setEmail("new@example.com");
        request.setPassword("password123");
        request.setName("테스트");
        request.setPhone("01012345678");

        User savedUser = User.builder()
                .id(1L).email("new@example.com").name("테스트")
                .role(User.Role.USER).enabled(true).build();

        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPw");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(tokenProvider.generateAccessToken("new@example.com")).thenReturn("access-token");
        when(tokenProvider.generateRefreshToken("new@example.com")).thenReturn("refresh-token");

        // Act
        AuthDto.AuthResponse response = authService.register(request);

        // Assert
        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("회원가입 실패 - 이미 사용 중인 이메일")
    void register_withDuplicateEmail_throwsIllegalArgumentException() {
        // Arrange
        AuthDto.RegisterRequest request = new AuthDto.RegisterRequest();
        request.setEmail("existing@example.com");
        request.setPassword("password123");
        request.setName("중복");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("이미 사용 중인 이메일");

        verify(userRepository, never()).save(any());
    }

    // ---- login ----

    @Test
    @DisplayName("로그인 성공 - 토큰 포함 응답 반환")
    void login_withValidCredentials_returnsAuthResponse() {
        // Arrange
        AuthDto.LoginRequest request = new AuthDto.LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("password123");

        Authentication auth = mock(Authentication.class);
        User user = User.builder()
                .id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(tokenProvider.generateAccessToken(auth)).thenReturn("access-token");
        when(tokenProvider.generateRefreshToken("user@example.com")).thenReturn("refresh-token");

        // Act
        AuthDto.AuthResponse response = authService.login(request);

        // Assert
        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
    }

    @Test
    @DisplayName("로그인 실패 - 잘못된 자격 증명")
    void login_withBadCredentials_throwsBadCredentialsException() {
        // Arrange
        AuthDto.LoginRequest request = new AuthDto.LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("wrongpassword");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act & Assert
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    // ---- refreshToken ----

    @Test
    @DisplayName("토큰 갱신 성공 - 새 토큰 반환")
    void refreshToken_withValidToken_returnsNewTokens() {
        // Arrange
        String refreshToken = "valid-refresh-token";
        User user = User.builder()
                .id(1L).email("user@example.com").name("사용자")
                .role(User.Role.USER).enabled(true).build();

        when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(tokenProvider.getEmailFromToken(refreshToken)).thenReturn("user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(tokenProvider.generateAccessToken("user@example.com")).thenReturn("new-access-token");
        when(tokenProvider.generateRefreshToken("user@example.com")).thenReturn("new-refresh-token");

        // Act
        AuthDto.AuthResponse response = authService.refreshToken(refreshToken);

        // Assert
        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh-token");
    }

    @Test
    @DisplayName("토큰 갱신 실패 - 유효하지 않은 리프레시 토큰")
    void refreshToken_withInvalidToken_throwsIllegalArgumentException() {
        // Arrange
        when(tokenProvider.validateToken("invalid-token")).thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> authService.refreshToken("invalid-token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("유효하지 않은 리프레시 토큰");
    }
}
