package com.abach42.superhero.login.mcptoken;

import static org.assertj.core.api.Assertions.assertThat;

import com.abach42.superhero.user.ApplicationUser;
import com.abach42.superhero.user.UserRole;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@DisplayName("MCP token")
class McpTokenTest {

    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");

    private ApplicationUser user;

    private McpToken subject;

    @BeforeEach
    void setUp() {
        user = new ApplicationUser("user@example.com", "secret", UserRole.USER);
        subject = new McpToken(UUID.randomUUID(), user, NOW, NOW.plus(Duration.ofDays(30)));
    }

    @Test
    @DisplayName("is active after issue")
    void isActiveAfterIssue() {
        assertThat(subject.isActive(NOW.plusSeconds(1))).isTrue();
    }

    @Test
    @DisplayName("is inactive after expiry")
    void isInactiveAfterExpiry() {
        assertThat(subject.isActive(NOW.plus(Duration.ofDays(30)))).isFalse();
    }

    @Test
    @DisplayName("is inactive after revoke, and the first revoke time stays")
    void isInactiveAfterRevoke() {
        subject.revoke(NOW.plusSeconds(10));
        subject.revoke(NOW.plusSeconds(20));

        assertThat(subject.isActive(NOW.plusSeconds(30))).isFalse();
        assertThat(subject.getRevokedAt()).isEqualTo(NOW.plusSeconds(10));
    }

    @Test
    @DisplayName("is inactive when its user is deleted")
    void isInactiveWhenUserDeleted() {
        user.setDeleted(true);

        assertThat(subject.isActive(NOW.plusSeconds(1))).isFalse();
    }

    @Test
    @DisplayName("records use at most once a minute")
    void recordsUseAtMostOnceAMinute() {
        assertThat(subject.markUsed(NOW)).isTrue();
        assertThat(subject.markUsed(NOW.plusSeconds(59))).isFalse();
        assertThat(subject.getLastUsedAt()).isEqualTo(NOW);

        assertThat(subject.markUsed(NOW.plusSeconds(61))).isTrue();
        assertThat(subject.getLastUsedAt()).isEqualTo(NOW.plusSeconds(61));
    }
}
