package com.equb.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.auth.config.JwtProperties;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-longer-than-32-characters";

    @Test
    void tokenIsSignedWithHs256AndHoldsTheUserAndAnExpiry() {
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtService jwtService = new JwtService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)), new JwtProperties(SECRET, 60));
        User user = new User("abel", "hash", Role.ADMIN);
        ReflectionTestUtils.setField(user, "id", 7L);

        // The decoder also checks the signature.
        Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(jwtService.createToken(user));

        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("username")).isEqualTo("abel");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(60));
    }
}
