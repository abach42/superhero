package com.abach42.superhero.login.mcptoken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Accepts an MCP token only while its stored record is active: issued, not revoked, not expired,
 * user not deleted. Records the last use.
 */
@Component
public class McpTokenValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error INACTIVE = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN,
            "MCP token unknown, revoked or expired", null);

    private final McpTokenRepository repository;

    public McpTokenValidator(McpTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Instant now = Instant.now();
        Optional<McpToken> token = parseId(jwt.getId())
                .flatMap(repository::findById)
                .filter(stored -> stored.isActive(now));

        if (token.isEmpty()) {
            return OAuth2TokenValidatorResult.failure(INACTIVE);
        }
        if (token.get().markUsed(now)) {
            repository.save(token.get());
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static Optional<UUID> parseId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
