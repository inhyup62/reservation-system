package com.reservation.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    // Secret must be ≥ 32 chars to satisfy HMAC-SHA256 key length requirement
    private static final String SECRET = "TestSecretKeyForUnitTestingPurpose123456789!!";
    private static final long EXPIRATION_MS = 3_600_000L;      // 1 hour
    private static final long REFRESH_EXPIRATION_MS = 86_400_000L; // 24 hours

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(SECRET, EXPIRATION_MS, REFRESH_EXPIRATION_MS);
    }

    @Test
    @DisplayName("이메일로 액세스 토큰 생성 후 이메일 추출")
    void generateAccessToken_returnsTokenContainingEmail() {
        // Arrange
        String email = "user@example.com";

        // Act
        String token = jwtTokenProvider.generateAccessToken(email);

        // Assert
        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo(email);
    }

    @Test
    @DisplayName("이메일로 리프레시 토큰 생성 후 이메일 추출")
    void generateRefreshToken_returnsTokenContainingEmail() {
        // Arrange
        String email = "user@example.com";

        // Act
        String token = jwtTokenProvider.generateRefreshToken(email);

        // Assert
        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo(email);
    }

    @Test
    @DisplayName("유효한 토큰 검증 - true 반환")
    void validateToken_withValidToken_returnsTrue() {
        // Arrange
        String token = jwtTokenProvider.generateAccessToken("user@example.com");

        // Act & Assert
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("형식이 잘못된 토큰 검증 - false 반환")
    void validateToken_withMalformedToken_returnsFalse() {
        assertThat(jwtTokenProvider.validateToken("not.a.valid.jwt")).isFalse();
    }

    @Test
    @DisplayName("빈 문자열 토큰 검증 - false 반환")
    void validateToken_withEmptyToken_returnsFalse() {
        assertThat(jwtTokenProvider.validateToken("")).isFalse();
    }

    @Test
    @DisplayName("만료된 토큰 검증 - false 반환")
    void validateToken_withExpiredToken_returnsFalse() {
        // Create a provider with -1s expiration to produce an already-expired token
        JwtTokenProvider expiredProvider = new JwtTokenProvider(SECRET, -1000L, -1000L);
        String expiredToken = expiredProvider.generateAccessToken("user@example.com");

        assertThat(jwtTokenProvider.validateToken(expiredToken)).isFalse();
    }

    @Test
    @DisplayName("액세스 토큰과 리프레시 토큰은 서로 다른 값")
    void accessAndRefreshTokens_areDifferent() {
        // Arrange
        String email = "user@example.com";

        // Act
        String accessToken = jwtTokenProvider.generateAccessToken(email);
        String refreshToken = jwtTokenProvider.generateRefreshToken(email);

        // Assert: tokens are different because their expiry times differ
        assertThat(accessToken).isNotEqualTo(refreshToken);
    }
}
