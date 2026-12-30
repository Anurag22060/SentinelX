package com.sentinelx.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/** Uses a local RSA key in place of Google's, so every claim check runs without the network. */
class GoogleTokenVerifierTest {
    private static final KeyPair GOOGLE = keyPair();
    private final GoogleTokenVerifier verifier = new GoogleTokenVerifier("client-1",
            NimbusJwtDecoder.withPublicKey((RSAPublicKey) GOOGLE.getPublic()).build());

    private static KeyPair keyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String token(KeyPair signer, Consumer<JWTClaimsSet.Builder> change) throws Exception {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer("https://accounts.google.com").audience("client-1").subject("1234567890")
                .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                .claim("email", "Person@Gmail.com").claim("email_verified", true);
        change.accept(claims);
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
        jwt.sign(new RSASSASigner(signer.getPrivate()));
        return jwt.serialize();
    }

    @Test
    void acceptsAValidTokenAndNormalisesTheEmail() throws Exception {
        assertThat(verifier.verify(token(GOOGLE, c -> { })))
                .isEqualTo(new GoogleTokenVerifier.Identity("1234567890", "person@gmail.com"));
    }

    static Stream<Arguments> badClaims() {
        return Stream.of(
                bad("another app's audience", c -> c.audience("someone-else")),
                bad("wrong issuer", c -> c.issuer("https://evil.example")),
                bad("expired", c -> c.expirationTime(Date.from(Instant.now().minusSeconds(600)))),
                bad("no expiry", c -> c.expirationTime(null)),
                bad("unverified email", c -> c.claim("email_verified", false)),
                bad("no email", c -> c.claim("email", null)),
                bad("third-party address without a Workspace domain", c -> c.claim("email", "p@example.com")));
    }

    private static Arguments bad(String name, Consumer<JWTClaimsSet.Builder> change) {
        return Arguments.of(name, change);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("badClaims")
    void rejectsBadClaims(String name, Consumer<JWTClaimsSet.Builder> change) throws Exception {
        String token = token(GOOGLE, change);
        assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsATokenNotSignedByGoogle() throws Exception {
        String forged = token(keyPair(), c -> { });
        assertThatThrownBy(() -> verifier.verify(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void isDisabledWithoutAClientId() {
        assertThat(new GoogleTokenVerifier("  ").enabled()).isFalse();
    }
}
