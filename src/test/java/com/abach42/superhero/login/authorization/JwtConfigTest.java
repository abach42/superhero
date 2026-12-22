package com.abach42.superhero.login.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@ExtendWith(MockitoExtension.class)
class JwtConfigTest {

    private static final PublicUrlProperties PUBLIC_URL =
            new PublicUrlProperties("https://localhost:8443");

    private static final String ISSUER = PUBLIC_URL.issuer();

    private static final String MCP_AUDIENCE = PUBLIC_URL.mcpAudience();

    private JwtConfig subject;

    @BeforeEach
    void setUp() {
        subject = new JwtConfig();
        String testTokenSecret = "test-secret-key-for-jwt-that-is-long-enough";
        ReflectionTestUtils.setField(subject, "tokenSecret", testTokenSecret);
    }

    @Test
    @DisplayName("should create JWT encoder with correct configuration")
    void shouldCreateJwtEncoderWithCorrectConfiguration() {
        JwtEncoder encoder = subject.jwtEncoder();

        assertThat(encoder).isInstanceOf(NimbusJwtEncoder.class);
        assertThat(encoder).isNotNull();
    }

    @Test
    @DisplayName("decoder accepts a token of its own issuer and audience")
    void decoderAcceptsOwnAudience() {
        String token = encode(ISSUER, MCP_AUDIENCE);

        Jwt jwt = subject.audienceJwtDecoder(PUBLIC_URL).apply(MCP_AUDIENCE).decode(token);

        assertThat(jwt.getAudience()).containsExactly(MCP_AUDIENCE);
    }

    @Test
    @DisplayName("decoder rejects a token for another audience")
    void decoderRejectsOtherAudience() {
        String token = encode(ISSUER, MCP_AUDIENCE);
        JwtDecoder apiDecoder = subject.audienceJwtDecoder(PUBLIC_URL)
                .apply(PUBLIC_URL.apiAudience());

        assertThatThrownBy(() -> apiDecoder.decode(token))
                .isInstanceOf(JwtValidationException.class);
    }

    @Test
    @DisplayName("decoder rejects a token of another issuer")
    void decoderRejectsOtherIssuer() {
        String token = encode("https://elsewhere.example.com", MCP_AUDIENCE);
        JwtDecoder mcpDecoder = subject.audienceJwtDecoder(PUBLIC_URL).apply(MCP_AUDIENCE);

        assertThatThrownBy(() -> mcpDecoder.decode(token))
                .isInstanceOf(JwtValidationException.class);
    }

    private String encode(String issuer, String audience) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject("test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        return subject.jwtEncoder().encode(subject.jwtParamBuilder().apply(claims))
                .getTokenValue();
    }

    @Test
    @DisplayName("should create JWT parameter builder function")
    void shouldCreateJwtParamBuilderFunction() {
        Function<JwtClaimsSet, JwtEncoderParameters> paramBuilder = subject.jwtParamBuilder();

        assertThat(paramBuilder).isNotNull();
    }

    @Test
    @DisplayName("should build JWT encoder parameters with correct algorithm")
    void shouldBuildJwtEncoderParametersWithCorrectAlgorithm() {
        Function<JwtClaimsSet, JwtEncoderParameters> paramBuilder = subject.jwtParamBuilder();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("test-user")
                .issuedAt(Instant.now())
                .build();

        JwtEncoderParameters parameters = paramBuilder.apply(claims);

        assertThat(parameters).isNotNull();
        assertThat(parameters.getJwsHeader().getAlgorithm()).isEqualTo(MacAlgorithm.HS256);
    }

    @Test
    @DisplayName("should use HS256 as MAC algorithm")
    void shouldUseHS256AsMacAlgorithm() {
        assertThat(JwtConfig.MAC_ALGORITHM).isEqualTo(MacAlgorithm.HS256);
    }
}
