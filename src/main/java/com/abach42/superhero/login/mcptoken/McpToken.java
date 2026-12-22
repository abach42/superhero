package com.abach42.superhero.login.mcptoken;

import com.abach42.superhero.user.ApplicationUser;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * An issued MCP token. Its id is the claim {@code jti} of the token, so a token is only accepted
 * as long as this record is active, and a user can revoke it.
 */
@Entity
@Table(name = "mcp_token")
public class McpToken {

    /** Last use is written at most this often, not on every MCP request. */
    static final Duration USE_RECORD_INTERVAL = Duration.ofMinutes(1);

    @Id
    private UUID id;

    // eager: checked while authenticating, outside of a persistence session
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private ApplicationUser user;

    private Instant createdAt;

    private Instant expiresAt;

    private Instant lastUsedAt;

    private Instant revokedAt;

    protected McpToken() {
    }

    public McpToken(UUID id, ApplicationUser user, Instant createdAt, Instant expiresAt) {
        this.id = id;
        this.user = user;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isActive(Instant now) {
        return revokedAt == null && now.isBefore(expiresAt)
                && !Boolean.TRUE.equals(user.getDeleted());
    }

    /** Revokes this token, a second revoke keeps the first time. */
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    /**
     * Records a use, at most once per {@link #USE_RECORD_INTERVAL}.
     *
     * @return whether the last use changed and needs to be saved
     */
    public boolean markUsed(Instant now) {
        if (lastUsedAt != null && !now.isAfter(lastUsedAt.plus(USE_RECORD_INTERVAL))) {
            return false;
        }
        lastUsedAt = now;
        return true;
    }

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
