package com.sentinelx.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sentinelx.entity.Role;
import com.sentinelx.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-that-is-long-enough-0123456789";

    private static User user() {
        User u = new User();
        u.setUsername("analyst");
        u.setRole(Role.FRAUD_ANALYST);
        return u;
    }

    @Test
    void roundTripsTheUsername() {
        JwtService jwt = new JwtService(new JwtProperties(SECRET, 5));
        assertThat(jwt.username(jwt.issue(user()).value())).isEqualTo("analyst");
    }

    @Test
    void rejectsExpiredAndForeignTokens() {
        JwtService jwt = new JwtService(new JwtProperties(SECRET, 5));
        String expired = new JwtService(new JwtProperties(SECRET, -5)).issue(user()).value();
        String foreign = new JwtService(new JwtProperties(SECRET + "x", 5)).issue(user()).value();
        assertThatThrownBy(() -> jwt.username(expired)).isInstanceOf(ExpiredJwtException.class);
        assertThatThrownBy(() -> jwt.username(foreign)).isInstanceOf(SignatureException.class);
    }

    @Test
    void refusesWeakSecret() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("short", 5)))
                .isInstanceOf(IllegalStateException.class);
    }
}
