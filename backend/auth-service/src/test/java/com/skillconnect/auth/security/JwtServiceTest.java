package com.skillconnect.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.skillconnect.auth.entity.Role;
import com.skillconnect.auth.entity.User;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "c2tpbGxjb25uZWN0LXNlY3JldC1rZXktZm9yLWxvY2FsLWRldi1vbmx5LTI1Ni1iaXRzLXNlY3VyZQ==";

    private final JwtService jwtService = new JwtService(TEST_SECRET, 86400000L);

    @Test
    void generateAndValidateToken_shouldExtractEmailUserIdAndRole() {
        User user = new User("SkillConnect Admin", "admin@skillconnect.com", "hashed", Role.ADMIN);
        user.setId(42L);

        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("admin@skillconnect.com");
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void validateToken_shouldReturnFalse_whenTokenTampered() {
        User user = new User("Aarav Sharma", "aarav@example.com", "hashed", Role.STUDENT);
        user.setId(7L);

        String token = jwtService.generateToken(user);
        String tamperedToken = token.substring(0, token.length() - 4) + "abcd";

        assertThat(jwtService.isTokenValid(tamperedToken)).isFalse();
    }
}
