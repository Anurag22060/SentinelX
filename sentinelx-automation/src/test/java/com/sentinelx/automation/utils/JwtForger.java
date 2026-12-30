package com.sentinelx.automation.utils;

import com.sentinelx.automation.config.Config;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Crafts tokens the application would never issue, for negative security tests. */
public final class JwtForger {
    private JwtForger() {
    }

    public static String expired(String username) {
        return sign(username, Config.jwtSecret(), Instant.now().minusSeconds(60));
    }

    public static String wrongSignature(String username) {
        return sign(username, "not-the-server-secret-but-long-enough-0123456789", Instant.now().plusSeconds(600));
    }

    private static String sign(String username, String secret, Instant expires) {
        return Jwts.builder().subject(username).claim("role", "ADMIN")
                .issuedAt(Date.from(expires.minusSeconds(600))).expiration(Date.from(expires))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
    }
}
