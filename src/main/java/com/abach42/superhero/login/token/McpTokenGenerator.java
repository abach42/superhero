package com.abach42.superhero.login.token;

import com.abach42.superhero.login.mcptoken.McpToken;
import com.abach42.superhero.login.mcptoken.McpTokenRepository;
import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.stereotype.Service;

/**
 * Long-lived token for MCP clients. An MCP client config holds a static bearer token and cannot
 * refresh it, so this token lives longer than a JWT but is only accepted on the MCP endpoint.
 * Each token is stored under its id, so it is only accepted while not revoked.
 */
@Service
public class McpTokenGenerator extends AbstractTokenGenerator {

    public static final int EXPIRATION_MINUTES = 30 * 24 * 60;

    private final McpTokenRepository mcpTokenRepository;

    public McpTokenGenerator(ApplicationUserService applicationUserService,
            JwtEncoder jwtEncoder, PublicUrlProperties publicUrl,
            McpTokenRepository mcpTokenRepository) {
        super(applicationUserService, jwtEncoder, publicUrl);
        this.mcpTokenRepository = mcpTokenRepository;
    }

    @Override
    String getAudience(PublicUrlProperties publicUrl) {
        return publicUrl.mcpAudience();
    }

    @Override
    public int getExpirationMinutes() {
        return EXPIRATION_MINUTES;
    }

    /**
     * Stores the token, so it can be listed and revoked.
     */
    @Override
    String createTokenId(Authentication authentication, Instant issuedAt, Instant expiresAt) {
        UUID id = UUID.randomUUID();
        mcpTokenRepository.save(new McpToken(id,
                applicationUserService.retrieveUserByEmail(authentication.getName()),
                issuedAt, expiresAt));
        return id.toString();
    }
}
