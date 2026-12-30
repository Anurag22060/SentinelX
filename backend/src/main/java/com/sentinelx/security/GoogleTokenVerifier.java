package com.sentinelx.security;

import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

/** Verifies Google ID tokens: signature against Google's published keys, issuer, audience, expiry and email. */
@Component
public class GoogleTokenVerifier {
    private static final String KEYS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final List<String> ISSUERS = List.of("https://accounts.google.com", "accounts.google.com");

    private final String clientId;
    private final NimbusJwtDecoder decoder;

    @Autowired
    public GoogleTokenVerifier(@Value("${sentinelx.google.client-id}") String clientId) {
        this(clientId, NimbusJwtDecoder.withJwkSetUri(KEYS).build());
    }

    GoogleTokenVerifier(String clientId, NimbusJwtDecoder decoder) {
        this.clientId = clientId.trim();
        this.decoder = decoder;
        OAuth2TokenValidator<Jwt> claims = jwt -> acceptable(jwt)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Unacceptable claims", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), claims));
    }

    private boolean acceptable(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        return jwt.getExpiresAt() != null
                && jwt.getSubject() != null
                && ISSUERS.contains(jwt.getClaimAsString("iss"))
                && jwt.getAudience() != null && jwt.getAudience().contains(clientId)
                && email != null && Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                // Google is authoritative only for Gmail and Workspace ("hd") addresses.
                && (email.toLowerCase(Locale.ROOT).endsWith("@gmail.com") || jwt.getClaimAsString("hd") != null);
    }

    public boolean enabled() {
        return !clientId.isEmpty();
    }

    public String clientId() {
        return clientId;
    }

    /** Throws {@link JwtException} unless the token is a valid Google ID token issued for this application. */
    public Identity verify(String idToken) {
        Jwt jwt = decoder.decode(idToken);
        return new Identity(jwt.getSubject(), jwt.getClaimAsString("email").toLowerCase(Locale.ROOT));
    }

    public record Identity(String subject, String email) {
    }
}
