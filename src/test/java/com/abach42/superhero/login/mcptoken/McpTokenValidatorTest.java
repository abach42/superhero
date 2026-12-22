package com.abach42.superhero.login.mcptoken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.abach42.superhero.user.ApplicationUser;
import com.abach42.superhero.user.UserRole;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@ExtendWith(MockitoExtension.class)
@DisplayName("MCP token validator")
class McpTokenValidatorTest {

    private static final UUID ID = UUID.randomUUID();

    @Mock
    private McpTokenRepository repository;

    private McpTokenValidator subject;

    private McpToken stored;

    @BeforeEach
    void setUp() {
        subject = new McpTokenValidator(repository);
        Instant now = Instant.now();
        stored = new McpToken(ID,
                new ApplicationUser("user@example.com", "secret", UserRole.USER),
                now, now.plus(Duration.ofDays(30)));
    }

    @Test
    @DisplayName("accepts an issued, active token and records its use once a minute")
    void acceptsActiveToken() {
        given(repository.findById(ID)).willReturn(Optional.of(stored));

        assertThat(subject.validate(jwtWithId(ID.toString())).hasErrors()).isFalse();
        assertThat(subject.validate(jwtWithId(ID.toString())).hasErrors()).isFalse();

        verify(repository, times(1)).save(stored);
    }

    @Test
    @DisplayName("rejects a token that was never issued")
    void rejectsUnknownToken() {
        given(repository.findById(ID)).willReturn(Optional.empty());

        assertThat(subject.validate(jwtWithId(ID.toString())).hasErrors()).isTrue();
    }

    @Test
    @DisplayName("rejects a revoked token")
    void rejectsRevokedToken() {
        stored.revoke(Instant.now());
        given(repository.findById(ID)).willReturn(Optional.of(stored));

        assertThat(subject.validate(jwtWithId(ID.toString())).hasErrors()).isTrue();
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("rejects a token without or with a malformed id")
    void rejectsMissingOrMalformedId() {
        assertThat(subject.validate(jwtWithId(null)).hasErrors()).isTrue();
        assertThat(subject.validate(jwtWithId("not-a-uuid")).hasErrors()).isTrue();
    }

    private static Jwt jwtWithId(String id) {
        Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "HS256")
                .subject("user@example.com");
        if (id != null) {
            builder.jti(id);
        }
        return builder.build();
    }
}
