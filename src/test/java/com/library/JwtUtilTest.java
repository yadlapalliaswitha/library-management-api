package com.library;

import com.library.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JwtUtil unit tests — validates jjwt 0.12.x integration.
 * Uses ReflectionTestUtils to inject @Value fields without a Spring context.
 */
@DisplayName("JwtUtil")
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "testSecretKeyForJwtThatIsAtLeast32CharsLong1234");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3_600_000L); // 1 hour

        userDetails = User.builder()
                .username("alice")
                .password("irrelevant")
                .authorities(Collections.emptyList())
                .build();
    }

    @Nested
    @DisplayName("generateToken()")
    class GenerateToken {

        @Test
        @DisplayName("generates a non-blank token")
        void generatesToken() {
            String token = jwtUtil.generateToken(userDetails);
            assertThat(token).isNotBlank();
        }

        @Test
        @DisplayName("token encodes the correct username")
        void encodesUsername() {
            String token = jwtUtil.generateToken(userDetails);
            assertThat(jwtUtil.extractUsername(token)).isEqualTo("alice");
        }
    }

    @Nested
    @DisplayName("isTokenValid()")
    class IsTokenValid {

        @Test
        @DisplayName("returns true for a fresh valid token")
        void returnsTrueForValidToken() {
            String token = jwtUtil.generateToken(userDetails);
            assertThat(jwtUtil.isTokenValid(token, userDetails)).isTrue();
        }

        @Test
        @DisplayName("returns false for a token signed with wrong secret")
        void returnsFalseForTamperedToken() {
            // Generate with current util, then validate with a different secret
            String token = jwtUtil.generateToken(userDetails);

            JwtUtil otherUtil = new JwtUtil();
            ReflectionTestUtils.setField(otherUtil, "secret",
                    "completelyDifferentSecretKey9876543210ABCDE");
            ReflectionTestUtils.setField(otherUtil, "expiration", 3_600_000L);

            assertThat(otherUtil.isTokenValid(token, userDetails)).isFalse();
        }

        @Test
        @DisplayName("returns false for an expired token")
        void returnsFalseForExpiredToken() {
            JwtUtil shortLived = new JwtUtil();
            ReflectionTestUtils.setField(shortLived, "secret",
                    "testSecretKeyForJwtThatIsAtLeast32CharsLong1234");
            ReflectionTestUtils.setField(shortLived, "expiration", -1L); // already expired

            String token = shortLived.generateToken(userDetails);
            assertThat(shortLived.isTokenValid(token, userDetails)).isFalse();
        }
    }
}
