package com.abach42.superhero.login.mcptoken;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AccessMode;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "mcpToken", accessMode = AccessMode.READ_ONLY)
public record McpTokenDto(
        @Schema(title = "token id", description = "Claim jti of the MCP token, used to revoke it")
        UUID id,

        @Schema(title = "issued at")
        Instant createdAt,

        @Schema(title = "expires at")
        Instant expiresAt,

        @Schema(title = "last used at", description = "Recorded at most once a minute, null if unused")
        Instant lastUsedAt,

        @Schema(title = "revoked at", description = "Null if not revoked")
        Instant revokedAt,

        @Schema(title = "active", description = "Accepted on /mcp: not revoked, not expired")
        boolean active
) {

    public static McpTokenDto fromDomain(McpToken token, Instant now) {
        return new McpTokenDto(token.getId(), token.getCreatedAt(), token.getExpiresAt(),
                token.getLastUsedAt(), token.getRevokedAt(), token.isActive(now));
    }
}
